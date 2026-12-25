package com.buildose.android.data

import com.apollographql.apollo.ApolloClient
import com.buildose.android.graphql.GetMeQuery

class AccountRepository(
  private val apolloClient: ApolloClient,
) {

  suspend fun getMe(): Result<AccountProfile> {
    return try {
      val response = apolloClient.query(GetMeQuery()).execute()
      if (response.exception != null) {
        Result.Failure(response.exception!!)
      } else if (response.hasErrors()) {
        Result.Failure(Exception(response.errors?.firstOrNull()?.message ?: "GraphQL error"))
      } else {
        val me = response.data?.me
          ?: return Result.Failure(Exception("Unable to load user profile"))

        val displayName = me.fullName?.takeIf { it.isNotBlank() }
          ?: me.clientProfile?.fullName?.takeIf { it.isNotBlank() }
          ?: me.emailAddress

        val companyName = me.builderProfile?.companyName
          ?: me.workingDealer?.name
          ?: me.workingBrand?.name

        val designation = me.builderProfile?.profession

        val location = listOfNotNull(
          me.workingDealer?.city,
          me.workingDealer?.state,
        ).filter { it.isNotBlank() }.joinToString(", ").takeIf { it.isNotBlank() }

        val verificationStatus = me.builderProfile?.verificationStatus?.name
          ?: if (me.verifiedBuilder) "VERIFIED" else null

        Result.Success(
          AccountProfile(
            id = me.id,
            displayName = displayName,
            email = me.emailAddress,
            phone = me.phoneNumber ?: me.clientProfile?.phoneNumber,
            roles = me.roles,
            companyName = companyName,
            designation = designation,
            location = location,
            verificationStatus = verificationStatus,
          ),
        )
      }
    } catch (e: Exception) {
      Result.Failure(e)
    }
  }
}
