package hu.blu3berry.avalon.startup

import hu.blu3berry.avalon.core.domain.model.RejoinTarget
import hu.blu3berry.avalon.core.domain.repository.RejoinRepository

/** Screen-level fake: the decision rules themselves are tested in `RejoinRepositoryImplTest`. */
class FakeRejoinRepository(
    private val find: suspend () -> RejoinTarget? = { null },
) : RejoinRepository {
    val remembered = mutableListOf<String>()
    var findCalls = 0
    var forgetCalls = 0

    override suspend fun remember(lobbyCode: String) { remembered += lobbyCode }
    override suspend fun forget() { forgetCalls++ }
    override suspend fun findRejoinTarget(): RejoinTarget? {
        findCalls++
        return find()
    }
}
