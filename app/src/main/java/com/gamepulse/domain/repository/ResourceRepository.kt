package com.gamepulse.domain.repository

import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import kotlinx.coroutines.flow.Flow

interface ResourceRepository {
    fun observeAll(): Flow<List<ResourceSnapshot>>

    fun observe(game: Game, resourceType: ResourceType): Flow<ResourceSnapshot?>

    suspend fun save(snapshot: ResourceSnapshot): Result<Unit>
}
