package com.example.coflow.repositories

import com.example.coflow.models.Role
import com.example.coflow.models.UserModel
import com.example.coflow.repositories.dto.ProjectUpdateDto
import com.example.coflow.repositories.dto.TaskUpdateDto
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Firebase Auth + профиль в `users/{uid}`.
 * В профиле хранятся `uid`, `name`, `email` и `createdAt` (Timestamp).
 * Если запись профиля не удалась, register() удаляет созданного Auth-пользователя.
 */
class FirebaseAuthRepositoryImpl(
    private val projectRepository: ProjectRepository = FirebaseProjectRepositoryImpl(),
    private val membershipRepository: MembershipRepository = FirebaseMembershipRepositoryImpl(),
    private val taskRepository: TaskRepository = FirebaseTaskRepositoryImpl(),
) : AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val usersCollection = db.collection("users")

    override suspend fun register(
        email: String,
        password: String,
        name: String,
    ): Result<UserModel> =
        try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user ?: throw Exception("Не удалось получить UID")
            val uid = firebaseUser.uid

            val user = UserModel(uid = uid, email = email, name = name)

            try {
                usersCollection
                    .document(uid)
                    .set(
                        mapOf(
                            "uid" to user.uid,
                            "email" to user.email,
                            "name" to user.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
            } catch (e: Exception) {
                // откат: не оставляем пользователя без профиля
                runCatching { firebaseUser.delete().await() }
                throw e
            }

            Result.success(user)
        } catch (e: Exception) {
            val msg =
                when (e) {
                    is FirebaseAuthWeakPasswordException -> "Пароль слишком простой (минимум 6 символов)"
                    is FirebaseAuthUserCollisionException -> "Пользователь с такой почтой уже существует"
                    is FirebaseAuthInvalidCredentialsException -> "Некорректный email"
                    else -> e.message ?: "Ошибка регистрации"
                }
            Result.failure(Exception(msg))
        }

    override suspend fun login(
        email: String,
        password: String,
    ): Result<UserModel> =
        try {
            auth.signInWithEmailAndPassword(email, password).await()
            val fbUser = auth.currentUser ?: throw Exception("Не удалось получить UID")
            val uid = fbUser.uid

            val doc = usersCollection.document(uid).get().await()
            val user =
                if (doc.exists()) {
                    doc
                        .toObject(UserModel::class.java)
                        ?.copy(uid = uid)
                        ?: throw Exception("Не удалось прочитать профиль")
                } else {
                    // Восстановление после сбоя register(): Auth есть, Firestore-до
                    // TODO: пересмотреть этот сомнительный функционал
                    val restored =
                        UserModel(
                            uid = uid,
                            email = fbUser.email.orEmpty(),
                            name = fbUser.displayName.orEmpty(),
                        )
                    usersCollection
                        .document(uid)
                        .set(
                            mapOf(
                                "uid" to restored.uid,
                                "email" to restored.email,
                                "name" to restored.name,
                                "createdAt" to FieldValue.serverTimestamp(),
                            ),
                        ).await()
                    restored
                }
            Result.success(user)
        } catch (e: Exception) {
            val msg =
                when (e) {
                    is FirebaseAuthInvalidCredentialsException -> "Неверная почта или пароль"
                    else -> e.message ?: "Ошибка входа"
                }
            Result.failure(Exception(msg))
        }

    override suspend fun signInWithGoogle(idToken: String): Result<UserModel> =
        try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = auth.signInWithCredential(credential).await()
            val fbUser = authResult.user ?: throw Exception("Не удалось получить пользователя")
            val uid = fbUser.uid
            val email = fbUser.email ?: throw Exception("Google-аккаунт не содержит email")
            val name = fbUser.displayName?.takeIf { it.isNotBlank() } ?: "Пользователь Google"

            val doc = usersCollection.document(uid).get().await()
            val user =
                if (doc.exists()) {
                    doc
                        .toObject(UserModel::class.java)
                        ?.copy(uid = uid)
                        ?: throw Exception("Не удалось прочитать профиль")
                } else {
                    val newUser = UserModel(uid = uid, name = name, email = email)
                    usersCollection
                        .document(uid)
                        .set(
                            mapOf(
                                "uid" to newUser.uid,
                                "email" to newUser.email,
                                "name" to newUser.name,
                                "createdAt" to FieldValue.serverTimestamp(),
                            ),
                        ).await()
                    newUser
                }
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Ошибка входа через Google"))
        }

    override fun logout() {
        auth.signOut()
    }

    override fun getCurrentUserUid(): String? = auth.currentUser?.uid

    override suspend fun deleteAccount(password: String): DeleteAccountResult {
        return try {
            val user = auth.currentUser ?: throw Exception("Пользователь не авторизован")
            val email = user.email ?: throw Exception("У аккаунта нет почты")

            if (password.isBlank()) {
                throw Exception("Введите пароль")
            }

            val uid = user.uid

            // 1. Разбираем проекты пользователя: что с ними делать и можно ли удалять.
            val plan = buildDeletionPlan(uid)

            // 2. Есть проекты, где пользователь — последний админ, но остались участники:
            //    пока не назначен новый админ, удаление блокируется.
            if (plan.blockingProjectTitles.isNotEmpty()) {
                return DeleteAccountResult.Blocked(plan.blockingProjectTitles)
            }

            // 3. Firebase разрешает удаление только после недавнего входа,
            //    поэтому подтверждаем личность паролем.
            user.reauthenticate(EmailAuthProvider.getCredential(email, password)).await()

            // 4. Проекты: передаём владение и/или удаляем те, где пользователь был один.
            plan.ownershipTransfers.forEach { (projectId, newOwnerId) ->
                projectRepository.updateProject(projectId, ProjectUpdateDto(ownerId = newOwnerId))
            }
            plan.projectIdsToDelete.forEach { projectId ->
                projectRepository.deleteProject(projectId)
            }

            // 5. Участие в проектах
            val memberships =
                db
                    .collection("memberships")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()
                    .documents
            memberships.forEach { it.reference.delete().await() }

            // 6. Задачи: убираем пользователя из исполнителей.
            //    Задачи, где он автор, остаются как есть.
            taskRepository
                .getByAssigneeId(uid)
                .getOrDefault(emptyList())
                .forEach { task ->
                    val remainingAssignees = task.assigneeId.filterNot { it == uid }
                    taskRepository.updateTask(task.id, TaskUpdateDto(assigneeId = remainingAssignees))
                }

            // 7. Уведомления пользователя — чтобы не осталось мусора
            val notifications =
                db
                    .collection("notifications")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()
                    .documents
            notifications.forEach { it.reference.delete().await() }

            // 8. Профиль пользователя
            usersCollection.document(uid).delete().await()

            // 9. Сам аккаунт Firebase Auth
            user.delete().await()

            DeleteAccountResult.Success
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            DeleteAccountResult.Failure("Сессия устарела. Войдите заново и повторите удаление")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            DeleteAccountResult.Failure("Неверный пароль")
        } catch (e: Exception) {
            DeleteAccountResult.Failure(e.message ?: "Не удалось удалить аккаунт")
        }
    }

    /** План удаления по проектам пользователя. */
    private data class DeletionPlan(
        val blockingProjectTitles: List<String>,
        val ownershipTransfers: Map<String, String>,
        val projectIdsToDelete: List<String>,
    )

    /**
     * Определяет судьбу каждого проекта пользователя [uid]:
     * где нужно передать владение, где удалить проект, а где удаление блокируется.
     */
    private suspend fun buildDeletionPlan(uid: String): DeletionPlan {
        val ownedProjects = projectRepository.getByOwnerId(uid).getOrDefault(emptyList())
        val userMemberships = membershipRepository.getByUserId(uid).getOrDefault(emptyList())

        val projectIds =
            (ownedProjects.map { it.id } + userMemberships.map { it.projectId })
                .filter { it.isNotBlank() }
                .distinct()

        val blockingTitles = mutableListOf<String>()
        val ownershipTransfers = mutableMapOf<String, String>()
        val projectIdsToDelete = mutableListOf<String>()

        projectIds.forEach { projectId ->
            val project = projectRepository.getById(projectId).getOrNull() ?: return@forEach
            if (project.isDeleted) return@forEach

            val projectMembers = membershipRepository.getByProjectId(projectId).getOrDefault(emptyList())

            val isAdmin =
                project.ownerId == uid ||
                    projectMembers.any { it.userId == uid && it.role == Role.OWNER }
            // Не админ: участие просто уберётся общим шагом удаления членств.
            if (!isAdmin) return@forEach

            val otherAdmins =
                buildSet {
                    if (project.ownerId.isNotBlank() && project.ownerId != uid) {
                        add(project.ownerId)
                    }
                    projectMembers
                        .filter { it.userId != uid && it.role == Role.OWNER }
                        .forEach { add(it.userId) }
                }
            val hasOtherMembers =
                projectMembers.any { it.userId != uid && it.role == Role.MEMBER }

            when {
                // Есть кому передать владение.
                otherAdmins.isNotEmpty() -> {
                    if (project.ownerId == uid) {
                        ownershipTransfers[projectId] = otherAdmins.first()
                    }
                }

                // Пользователь — последний админ, но в проекте ещё есть люди.
                hasOtherMembers -> {
                    blockingTitles += project.title
                }

                // Кроме пользователя в проекте никого нет.
                else -> {
                    projectIdsToDelete += projectId
                }
            }
        }

        return DeletionPlan(
            blockingProjectTitles = blockingTitles,
            ownershipTransfers = ownershipTransfers,
            projectIdsToDelete = projectIdsToDelete,
        )
    }
}
