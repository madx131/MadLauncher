package com.madlauncher.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentScopesTest {
    private val all = AgentTools.all
    private fun names(tools: List<AgentTool>) = tools.map { it.name }.toSet()

    // ---- tool -> scope mapping

    @Test
    fun everyToolIsMappedToKnownScopes() {
        assertTrue(all.isNotEmpty())
        all.forEach { t ->
            assertTrue("${t.name} has no scope", t.scopes.isNotEmpty())
            t.scopes.forEach { s -> assertNotNull("${t.name} uses unknown scope @s", Scopes.byId[s]) }
        }
        assertEquals("tool names must be unique", all.size, all.map { it.name }.toSet().size)
    }

    @Test
    fun mappingMatchesWhatEachToolDoes() {
        val byName = all.associateBy { it.name }
        fun scopeOf(n: String) = byName.getValue(n).scopes
        assertEquals(setOf(Scopes.INTERNET), scopeOf("web_search"))
        assertEquals(setOf(Scopes.INTERNET), scopeOf("fetch_url"))
        assertEquals(setOf(Scopes.INTERNET), scopeOf("open_url"))
        assertEquals(setOf(Scopes.SKILLS), scopeOf("read_skill"))
        assertEquals(setOf(Scopes.ALARMS), scopeOf("set_alarm"))
        assertEquals(setOf(Scopes.ALARMS), scopeOf("set_timer"))
        assertEquals(setOf(Scopes.CALENDAR), scopeOf("create_event"))
        assertEquals(setOf(Scopes.NAVIGATION), scopeOf("nav_action"))
        assertEquals(setOf(Scopes.FILES), scopeOf("storage_status"))
        assertEquals(setOf(Scopes.FILES), scopeOf("list_folder"))
        assertEquals(setOf(Scopes.PHOTOS), scopeOf("recent_photos"))
        assertEquals(setOf(Scopes.CONTACTS), scopeOf("find_contact"))
        assertEquals(setOf(Scopes.LOCATION), scopeOf("get_location"))
        assertEquals(setOf(Scopes.CAMERA), scopeOf("open_camera"))
        assertEquals(setOf(Scopes.PHONE_SMS), scopeOf("call_number"))
        assertEquals(setOf(Scopes.PHONE_SMS), scopeOf("send_sms"))
        assertEquals(setOf(Scopes.NOTIFICATIONS), scopeOf("show_notification"))
        listOf("flashlight", "set_volume", "set_brightness", "open_settings", "open_app", "battery_status", "share_text")
            .forEach { assertEquals(it, setOf(Scopes.DEVICE), scopeOf(it)) }
    }

    @Test
    fun scopeListHasNoDuplicatesAndEveryScopeHasWords() {
        assertEquals(Scopes.all.size, Scopes.all.map { it.id }.toSet().size)
        Scopes.all.forEach { assertTrue(it.title.isNotBlank() && it.summary.isNotBlank() && it.why.isNotBlank()) }
    }

    // ---- filtering

    @Test
    fun newAgentSeesNoTools() {
        assertTrue(ScopeFilter.visible(all, PermissionGrants()).isEmpty())
    }

    @Test
    fun searchAssistantOnlySeesInternetTools() {
        val g = PermissionGrants().with(Scopes.INTERNET, ScopeState.ALLOWED)
        val seen = names(ScopeFilter.visible(all, g))
        assertEquals(setOf("web_search", "fetch_url", "open_url"), seen)
        assertFalse("find_contact" in seen)
        assertFalse("recent_photos" in seen)
    }

    @Test
    fun storageAssistantSeesFilesAndPhotosButNotContacts() {
        val g = PermissionGrants().with(Scopes.FILES, ScopeState.ALLOWED).with(Scopes.PHOTOS, ScopeState.ALLOWED)
        val seen = names(ScopeFilter.visible(all, g))
        assertEquals(setOf("storage_status", "list_folder", "recent_photos"), seen)
    }

    @Test
    fun allowOnceShowsToolsForThatTurnOnly() {
        val g = PermissionGrants()
        assertTrue(names(ScopeFilter.visible(all, g, once = setOf(Scopes.ALARMS))).containsAll(setOf("set_alarm", "set_timer")))
        assertTrue(ScopeFilter.visible(all, g).isEmpty())
    }

    @Test
    fun notAllowedAndAskBothHideTools() {
        val g = PermissionGrants().with(Scopes.INTERNET, ScopeState.NOT_ALLOWED)
        assertTrue(ScopeFilter.visible(all, g).isEmpty())
        assertEquals(listOf(Scopes.INTERNET), ScopeFilter.missing(all.first { it.name == "web_search" }, g))
    }

    @Test
    fun disabledToolsAndSkillsStayHidden() {
        val g = PermissionGrants().with(Scopes.INTERNET, ScopeState.ALLOWED).with(Scopes.SKILLS, ScopeState.ALLOWED)
        assertFalse("web_search" in names(ScopeFilter.visible(all, g, disabledTools = setOf("web_search"))))
        assertFalse("read_skill" in names(ScopeFilter.visible(all, g, hasSkills = false)))
        assertTrue("read_skill" in names(ScopeFilter.visible(all, g, hasSkills = true)))
    }

    @Test
    fun requestableSkipsGrantedRefusedAndToolLessScopes() {
        val g = PermissionGrants().with(Scopes.INTERNET, ScopeState.ALLOWED).with(Scopes.CONTACTS, ScopeState.NOT_ALLOWED)
        val ids = ScopeFilter.requestable(all, g).map { it.id }
        assertFalse(Scopes.INTERNET in ids)
        assertFalse(Scopes.CONTACTS in ids)
        assertFalse("microphone has no tool yet", Scopes.MICROPHONE in ids)
        assertTrue(Scopes.PHOTOS in ids)
        assertFalse(Scopes.ALARMS in ScopeFilter.requestable(all, g, once = setOf(Scopes.ALARMS)).map { it.id })
    }

    @Test
    fun userRequestsTriggerTheRightScopeOnly() {
        val none = PermissionGrants()
        fun detect(t: String, g: PermissionGrants = none) = ScopeFilter.detect(t, g, emptySet(), all).map { it.id }
        assertTrue(Scopes.INTERNET in detect("What's the weather in Paris?"))
        assertTrue(Scopes.PHOTOS in detect("show my recent photos"))
        assertTrue(Scopes.CONTACTS in detect("find Dana in my contacts"))
        assertTrue(Scopes.ALARMS in detect("set an alarm for 7"))
        assertTrue(Scopes.DEVICE in detect("turn on the flashlight"))
        assertTrue(Scopes.NAVIGATION in detect("go back"))
        assertTrue(detect("hello, how are you?").isEmpty())
        // already allowed or refused: no new request
        assertFalse(Scopes.INTERNET in detect("weather today", none.with(Scopes.INTERNET, ScopeState.ALLOWED)))
        assertFalse(Scopes.INTERNET in detect("weather today", none.with(Scopes.INTERNET, ScopeState.NOT_ALLOWED)))
        // a search assistant asked about photos still has to ask
        assertEquals(listOf(Scopes.PHOTOS), detect("list my photos", none.with(Scopes.INTERNET, ScopeState.ALLOWED)))
    }

    @Test
    fun scopeLookupAcceptsIdsAndTitles() {
        assertEquals(Scopes.PHONE_SMS, Scopes.find("phone_sms")?.id)
        assertEquals(Scopes.PHOTOS, Scopes.find("Photos & media")?.id)
        assertEquals(Scopes.INTERNET, Scopes.find(" Internet ")?.id)
        assertNull(Scopes.find("teleport"))
        assertNull(Scopes.find(""))
    }

    @Test
    fun requestToolListsOnlyWhatCanStillBeAsked() {
        val tool = RequestAccessTool(listOf(Scopes.byId.getValue(Scopes.PHOTOS), Scopes.byId.getValue(Scopes.CONTACTS)))
        assertTrue(tool.description.contains("photos") && tool.description.contains("contacts"))
        assertFalse(tool.description.contains("internet"))
        assertEquals("request_access", tool.name)
        assertTrue(tool.scopes.isEmpty())
    }

    // ---- Android runtime permissions

    @Test
    fun androidPermissionsFollowTheSdk() {
        assertEquals(listOf("android.permission.READ_CONTACTS"), Scopes.androidPermissions(Scopes.CONTACTS, 34))
        assertEquals(listOf("android.permission.READ_MEDIA_IMAGES"), Scopes.androidPermissions(Scopes.PHOTOS, 34))
        assertEquals(listOf("android.permission.READ_EXTERNAL_STORAGE"), Scopes.androidPermissions(Scopes.PHOTOS, 30))
        assertTrue(Scopes.androidPermissions(Scopes.FILES, 34).isEmpty())
        assertEquals(listOf("android.permission.POST_NOTIFICATIONS"), Scopes.androidPermissions(Scopes.NOTIFICATIONS, 33))
        assertTrue(Scopes.androidPermissions(Scopes.NOTIFICATIONS, 30).isEmpty())
        assertTrue(Scopes.androidPermissions(Scopes.INTERNET, 34).isEmpty())
        assertTrue(Scopes.androidPermissions(Scopes.NAVIGATION, 34).isEmpty())
    }

    // ---- persistence

    @Test
    fun grantsPersistPerAgentId() {
        val kv = MapStore()
        val store = GrantStore(kv)
        store.set("a", Scopes.INTERNET, ScopeState.ALLOWED)
        store.set("a", Scopes.CONTACTS, ScopeState.NOT_ALLOWED)
        store.set("b", Scopes.PHOTOS, ScopeState.ALLOWED)
        val reopened = GrantStore(kv) // a fresh object over the same storage = an app restart
        assertEquals(ScopeState.ALLOWED, reopened.load("a").state(Scopes.INTERNET))
        assertEquals(ScopeState.NOT_ALLOWED, reopened.load("a").state(Scopes.CONTACTS))
        assertEquals(ScopeState.ASK, reopened.load("a").state(Scopes.PHOTOS))
        assertEquals(setOf(Scopes.PHOTOS), reopened.load("b").allowed())
        assertEquals(ScopeState.ASK, reopened.load("c").state(Scopes.INTERNET))
    }

    @Test
    fun changingBackToAskAndResetClearTheEntry() {
        val store = GrantStore(MapStore())
        store.set("a", Scopes.INTERNET, ScopeState.NOT_ALLOWED)
        store.set("a", Scopes.INTERNET, ScopeState.ASK)
        assertEquals(PermissionGrants(), store.load("a"))
        store.set("a", Scopes.CAMERA, ScopeState.ALLOWED)
        store.reset("a")
        assertEquals(ScopeState.ASK, store.load("a").state(Scopes.CAMERA))
    }

    @Test
    fun corruptOrEmptySavesLoadAsNoAccess() {
        assertEquals(PermissionGrants(), PermissionGrants.fromJson(null))
        assertEquals(PermissionGrants(), PermissionGrants.fromJson("not json"))
        val g = PermissionGrants.fromJson("""{"internet":"allow","x":"maybe"}""")
        assertEquals(setOf(Scopes.INTERNET), g.allowed())
    }

    // ---- migration

    @Test
    fun migrationKeepsInternetAndDeviceControlsOnly() {
        val g = PermissionGrants.migrate(setOf("internet", "phone"))
        assertEquals(setOf(Scopes.INTERNET, Scopes.DEVICE), g.allowed())
        assertEquals(ScopeState.ASK, g.state(Scopes.ALARMS))
        assertEquals(ScopeState.ASK, g.state(Scopes.NAVIGATION))
        assertEquals(ScopeState.ASK, g.state(Scopes.CONTACTS))
        assertTrue(PermissionGrants.migrate(emptySet()).allowed().isEmpty())
    }

    @Test
    fun migrationRunsOnceAndNeverGrantsNewAgents() {
        val kv = MapStore()
        val store = GrantStore(kv)
        val old = LocalAgent(id = "old", capabilities = setOf("internet", "phone"))
        store.migrateOnce(listOf(old))
        assertEquals(setOf(Scopes.INTERNET, Scopes.DEVICE), store.load("old").allowed())
        // the user later revokes Internet; a second start must not bring it back
        store.set("old", Scopes.INTERNET, ScopeState.NOT_ALLOWED)
        val fresh = LocalAgent(id = "new", capabilities = setOf("internet"))
        store.migrateOnce(listOf(old, fresh))
        assertEquals(ScopeState.NOT_ALLOWED, store.load("old").state(Scopes.INTERNET))
        assertTrue(store.load("new").allowed().isEmpty())
    }

    // ---- templates

    @Test
    fun templatesSuggestTheRightScopesAndGrantNothing() {
        assertEquals(listOf(Scopes.INTERNET), AgentTemplates.byId("search")!!.suggested)
        assertEquals(listOf(Scopes.FILES, Scopes.PHOTOS), AgentTemplates.byId("files")!!.suggested)
        assertEquals(listOf(Scopes.DEVICE, Scopes.ALARMS, Scopes.CALENDAR), AgentTemplates.byId("phone")!!.suggested)
        assertTrue(AgentTemplates.byId("blank")!!.suggested.isEmpty())
        AgentTemplates.all.forEach { t -> t.suggested.forEach { assertNotNull(Scopes.byId[it]) } }
        // a brand-new agent has no saved grants, whatever template it came from
        assertTrue(GrantStore(MapStore()).load("fresh").allowed().isEmpty())
    }
    @Test
    fun lockNotesAreSavedAsCodesAndOldEnglishNotesStillRead() {
        val code = AccessNote.encode(AccessNote.ALWAYS, Scopes.INTERNET, "My | agent")
        val p = AccessNote.decode(code)!!
        assertEquals(AccessNote.ALWAYS, p.kind)
        assertEquals(Scopes.INTERNET, p.scopeId)
        assertEquals("My | agent", p.agentName)
        assertEquals(AccessNote.DENY, AccessNote.decode("Denied Photos & media for Files assistant")!!.kind)
        assertEquals(Scopes.PHOTOS, AccessNote.decode("Denied Photos & media for Files assistant")!!.scopeId)
        assertEquals(AccessNote.ONCE, AccessNote.decode("Allowed Internet once")!!.kind)
        assertEquals(AccessNote.SKIP, AccessNote.decode("Skipped Calendar")!!.kind)
        assertNull(AccessNote.decode("something else"))
    }

    @Test
    fun whyCodesDecodeAndModelReasonsStayAsWritten() {
        val photos = Scopes.byId.getValue(Scopes.PHOTOS)
        assertEquals(AccessWhy.Parsed.Message, AccessWhy.decode(AccessWhy.MESSAGE, photos))
        assertEquals(AccessWhy.Parsed.ScopeWhy(Scopes.PHOTOS), AccessWhy.decode(AccessWhy.scope(Scopes.PHOTOS), photos))
        assertEquals(AccessWhy.Parsed.ScopeWhy(Scopes.PHOTOS), AccessWhy.decode(photos.why, photos))
        assertEquals(AccessWhy.Parsed.Wants("turn the flashlight on"), AccessWhy.decode(AccessWhy.WANTS + "turn the flashlight on", photos))
        assertEquals(AccessWhy.Parsed.Free("to find your pictures"), AccessWhy.decode("to find your pictures", photos))
    }
}
