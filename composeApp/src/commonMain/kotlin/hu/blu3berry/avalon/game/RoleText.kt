package hu.blu3berry.avalon.game

import hu.blu3berry.avalon.core.domain.model.Role

/** What a role is called at the table. */
val Role.displayName: String
    get() = when (this) {
        Role.PERCIVAL -> "Percival"
        Role.MERLIN -> "Merlin"
        Role.SERVANT_OF_ARTHUR -> "Loyal servant of Arthur"
        Role.ARNOLD -> "Arnold"
        Role.ASSASSIN -> "Assassin"
        Role.MORGANA -> "Morgana"
        Role.MORDRED -> "Mordred"
        Role.OBERON -> "Oberon"
        Role.MINION_OF_MORDRED -> "Minion of Mordred"
    }

/** One-line reminder of a role's ability, where the name alone does not say it. */
val Role.abilityHint: String?
    get() = when (this) {
        Role.ARNOLD -> "A loyal servant this game. If the table plays again, you are the first king."
        else -> null
    }
