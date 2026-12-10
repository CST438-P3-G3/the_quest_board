package com.example.service

import com.example.repository.HouseholdMemberRepository
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class HouseholdMembershipLookupService (
    private val householdMemberRepository: HouseholdMemberRepository
){
    /*
    Get all the household ids containing the user.
     */
    fun getUsersHouseholdIds(currentUser: UUID) : List<UUID>{
        return householdMemberRepository
            .findAllByUserId(currentUser)
            .map {it.householdId}
    }
}
