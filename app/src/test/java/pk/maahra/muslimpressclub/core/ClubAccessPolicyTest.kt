package pk.maahra.muslimpressclub.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubAccessPolicyTest {
    @Test
    fun ordinaryUserCanOnlyReadPublicModules() {
        val user = ClubAccessSession(role = ClubRole.USER)
        listOf("news", "notices", "meetings", "activities").forEach { module ->
            assertTrue("$module should be readable", ClubAccessPolicy.isAllowed(user, module, ClubAction.READ))
            assertFalse("$module must remain read-only", ClubAccessPolicy.isAllowed(user, module, ClubAction.CREATE))
            assertFalse("$module must remain read-only", ClubAccessPolicy.isAllowed(user, module, ClubAction.DELETE))
        }
        listOf("members", "finance", "receipts", "elections", "admin_access", "backup_restore", "governance", "usage_audit").forEach { module ->
            assertFalse("$module must remain private", ClubAccessPolicy.isAllowed(user, module, ClubAction.READ))
        }
    }

    @Test
    fun adminWithoutActiveGrantIsDenied() {
        val admin = ClubAccessSession(
            role = ClubRole.ADMIN,
            memberNo = "M-100",
            grantId = "G-100",
            permissions = setOf("ممبر شامل / ترمیم کرنا"),
            grantActive = false
        )
        assertFalse(ClubAccessPolicy.isAllowed(admin, "members", ClubAction.READ))
        assertFalse(ClubAccessPolicy.isAllowed(admin, "members", ClubAction.CREATE))
    }

    @Test
    fun adminEditPermissionDoesNotGrantDeleteOrApproval() {
        val admin = ClubAccessSession(
            role = ClubRole.ADMIN,
            memberNo = "M-100",
            grantId = "G-100",
            permissions = setOf("ممبر شامل / ترمیم کرنا"),
            grantActive = true
        )
        assertTrue(ClubAccessPolicy.isAllowed(admin, "members", ClubAction.READ))
        assertTrue(ClubAccessPolicy.isAllowed(admin, "members", ClubAction.CREATE))
        assertTrue(ClubAccessPolicy.isAllowed(admin, "members", ClubAction.UPDATE))
        assertFalse(ClubAccessPolicy.isAllowed(admin, "members", ClubAction.DELETE))
        assertFalse(ClubAccessPolicy.isAllowed(admin, "members", ClubAction.APPROVE))
    }

    @Test
    fun approvalRequiresItsOwnPermission() {
        val admin = ClubAccessSession(
            role = ClubRole.ADMIN,
            memberNo = "M-101",
            grantId = "G-101",
            permissions = setOf("ممبرشپ منظوری"),
            grantActive = true
        )
        assertTrue(ClubAccessPolicy.isAllowed(admin, "members", ClubAction.APPROVE))
        assertFalse(ClubAccessPolicy.isAllowed(admin, "members", ClubAction.CREATE))
    }

    @Test
    fun socialPublishingRequiresItsOwnExplicitGrant() {
        val user = ClubAccessSession(role = ClubRole.USER, memberNo = "M-300")
        assertFalse(ClubAccessPolicy.isAllowed(user, "social_publishing", ClubAction.READ))

        val adminWithoutGrant = ClubAccessSession(
            role = ClubRole.ADMIN, memberNo = "M-301", grantId = "G-301",
            permissions = setOf("کارکردگی رپورٹس"), grantActive = true
        )
        assertFalse(ClubAccessPolicy.isAllowed(adminWithoutGrant, "social_publishing", ClubAction.READ))

        val socialAdmin = adminWithoutGrant.copy(
            permissions = setOf("سوشل میڈیا اور رکن کی خبریں")
        )
        assertTrue(ClubAccessPolicy.isAllowed(socialAdmin, "social_publishing", ClubAction.READ))
        assertTrue(ClubAccessPolicy.isAllowed(socialAdmin, "social_publishing", ClubAction.CREATE))
        assertTrue(ClubAccessPolicy.isAllowed(socialAdmin, "social_publishing", ClubAction.UPDATE))
        assertFalse(ClubAccessPolicy.isAllowed(socialAdmin, "social_publishing", ClubAction.DELETE))
        assertFalse(ClubAccessPolicy.isAllowed(socialAdmin, "social_publishing", ClubAction.APPROVE))
    }

    @Test
    fun unknownModulesFailClosedForAdmin() {
        val admin = ClubAccessSession(
            role = ClubRole.ADMIN,
            memberNo = "M-102",
            grantId = "G-102",
            permissions = setOf("تمام انتظامی ترتیبات"),
            grantActive = true
        )
        assertFalse(ClubAccessPolicy.isAllowed(admin, "unknown_module", ClubAction.READ))
    }
    @Test
    fun governanceAndUsageAuditAreSuperAdminOnly() {
        val user = ClubAccessSession(role = ClubRole.USER)
        val admin = ClubAccessSession(
            role = ClubRole.ADMIN,
            memberNo = "M-200",
            grantId = "G-200",
            permissions = setOf("تمام انتظامی ترتیبات"),
            grantActive = true
        )
        val superAdmin = ClubAccessSession(role = ClubRole.SUPER_ADMIN)
        listOf("governance", "usage_audit").forEach { module ->
            assertFalse(ClubAccessPolicy.isAllowed(user, module, ClubAction.READ))
            assertFalse(ClubAccessPolicy.isAllowed(admin, module, ClubAction.READ))
            assertTrue(ClubAccessPolicy.isAllowed(superAdmin, module, ClubAction.READ))
            assertTrue(ClubAccessPolicy.isAllowed(superAdmin, module, ClubAction.UPDATE))
        }
    }

}
