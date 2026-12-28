package pk.maahra.muslimpressclub

import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions

/**
 * Authentication/data boundary for the club app.
 *
 * Google credentials are supplied by the UI layer (Credential Manager).
 * No SMS/phone authentication is used by this module.
 *
 * IMPORTANT: Role changes must be performed by trusted server/Admin SDK code
 * and protected by Firestore Security Rules. Never trust a role supplied by
 * the Android client.
 */
data class ClubAccount(
    val uid: String,
    val email: String,
    val displayName: String,
    val role: String,
    val permissions: List<String>
)

class FirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun addAuthStateListener(listener: (FirebaseUser?) -> Unit): FirebaseAuth.AuthStateListener {
        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            listener(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(authListener)
        return authListener
    }

    fun removeAuthStateListener(listener: FirebaseAuth.AuthStateListener) {
        auth.removeAuthStateListener(listener)
    }

    fun signInWithGoogleCredential(
        credential: AuthCredential,
        onComplete: (Result<ClubAccount>) -> Unit
    ) {
        auth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user == null) {
                    onComplete(Result.failure(IllegalStateException("Google sign-in returned no user.")))
                } else {
                    // Attempt the server-side bootstrap on every sign-in. Only the
                    // exact verified bootstrap email is accepted by the callable;
                    // ordinary members safely continue with their existing role.
                    FirebaseFunctions.getInstance()
                        .getHttpsCallable("bootstrapSuperAdmin")
                        .call()
                        .addOnCompleteListener { bootstrapTask ->
                            if (bootstrapTask.isSuccessful) {
                                user.getIdToken(true).addOnCompleteListener {
                                    createOrLoadMemberProfile(user, onComplete)
                                }
                            } else {
                                createOrLoadMemberProfile(user, onComplete)
                            }
                        }
                }
            }
            .addOnFailureListener { error -> onComplete(Result.failure(error)) }
    }

    private fun createOrLoadMemberProfile(
        user: FirebaseUser,
        onComplete: (Result<ClubAccount>) -> Unit
    ) {
        val profileRef = db.collection("clubAccounts").document(user.uid)
        profileRef.get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    onComplete(Result.success(snapshot.toClubAccount(user)))
                } else {
                    val profile = hashMapOf(
                        "uid" to user.uid,
                        "email" to (user.email ?: ""),
                        "displayName" to (user.displayName ?: ""),
                        "photoUrl" to (user.photoUrl?.toString() ?: ""),
                        "role" to "MEMBER",
                        "permissions" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    profileRef.set(profile)
                        .addOnSuccessListener {
                            onComplete(
                                Result.success(
                                    ClubAccount(
                                        uid = user.uid,
                                        email = user.email.orEmpty(),
                                        displayName = user.displayName.orEmpty(),
                                        role = "MEMBER",
                                        permissions = emptyList()
                                    )
                                )
                            )
                        }
                        .addOnFailureListener {
                            onComplete(Result.success(user.toDefaultMemberAccount()))
                        }
                }
            }
            .addOnFailureListener {
                onComplete(Result.success(user.toDefaultMemberAccount()))
            }
    }

    private fun FirebaseUser.toDefaultMemberAccount() = ClubAccount(
        uid = uid,
        email = email.orEmpty(),
        displayName = displayName.orEmpty(),
        role = "MEMBER",
        permissions = emptyList()
    )

    fun loadCurrentAccount(onComplete: (Result<ClubAccount?>) -> Unit) {
        val user = auth.currentUser
        if (user == null) {
            onComplete(Result.success(null))
            return
        }
        db.collection("clubAccounts").document(user.uid).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) onComplete(Result.success(snapshot.toClubAccount(user)))
                else onComplete(Result.success(null))
            }
            .addOnFailureListener { error -> onComplete(Result.failure(error)) }
    }

    fun signOut() {
        auth.signOut()
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toClubAccount(
        user: FirebaseUser
    ): ClubAccount {
        return ClubAccount(
            uid = getString("uid") ?: user.uid,
            email = getString("email") ?: user.email.orEmpty(),
            displayName = getString("displayName") ?: user.displayName.orEmpty(),
            role = getString("role") ?: "MEMBER",
            permissions = get("permissions") as? List<String> ?: emptyList()
        )
    }
}
