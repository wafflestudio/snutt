package com.wafflestudio.snutt.notification.repository

import com.wafflestudio.snutt.common.extension.desc
import com.wafflestudio.snutt.common.extension.isEqualTo
import com.wafflestudio.snutt.notification.data.Notification
import com.wafflestudio.snutt.users.data.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.reactive.awaitSingle
import org.springframework.data.mongodb.core.ReactiveMongoTemplate
import org.springframework.data.mongodb.core.find
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.data.mongodb.core.query.gt
import org.springframework.data.mongodb.core.query.inValues
import org.springframework.data.mongodb.core.updateFirst
import java.time.LocalDateTime

interface NotificationCustomRepository {
    suspend fun markChecked(userId: String)

    fun findNotifications(
        userId: String,
        createdAt: LocalDateTime,
        offset: Long,
        limit: Int,
    ): Flow<Notification>
}

class NotificationRepositoryImpl(
    private val reactiveMongoTemplate: ReactiveMongoTemplate,
) : NotificationCustomRepository {
    override suspend fun markChecked(userId: String) {
        reactiveMongoTemplate
            .updateFirst<User>(
                Query.query(User::id isEqualTo userId),
                Update().max(User::notificationCheckedAt.name, LocalDateTime.now()),
            ).awaitSingle()
    }

    override fun findNotifications(
        userId: String,
        createdAt: LocalDateTime,
        offset: Long,
        limit: Int,
    ) = reactiveMongoTemplate
        .find<Notification>(
            Query
                .query(
                    Criteria().andOperator(
                        Notification::createdAt gt createdAt,
                        Notification::userId inValues listOf(userId, null),
                    ),
                ).apply {
                    with(Notification::createdAt.desc())
                    skip(offset)
                    limit(limit)
                },
        ).asFlow()
}
