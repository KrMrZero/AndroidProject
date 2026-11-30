package com.example.coflow.repositories

/**
 * Результат попытки удаления аккаунта пользователя.
 *
 * Удаление — это не только Auth-аккаунт: сначала нужно разобраться с проектами
 * и задачами, поэтому результат бывает трёх видов.
 */
sealed interface DeleteAccountResult {
    /** Аккаунт и связанные данные удалены. */
    data object Success : DeleteAccountResult

    /**
     * Удаление заблокировано: пользователь — единственный админ в проектах,
     * где ещё остались другие участники. Пока не назначен новый админ
     * (не передано владение), аккаунт удалить нельзя.
     *
     * @property projectTitles названия проектов, где нужно назначить нового админа.
     */
    data class Blocked(
        val projectTitles: List<String>,
    ) : DeleteAccountResult

    /** Удалить не удалось (неверный пароль, нет сети и т. п.). */
    data class Failure(
        val message: String,
    ) : DeleteAccountResult
}
