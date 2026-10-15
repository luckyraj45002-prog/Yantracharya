import os
import re
import unittest

class TestUiAndAutonomousEngine(unittest.TestCase):
    def setUp(self):
        self.repo_root = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
        self.java_dir = os.path.join(self.repo_root, "anya-android", "app", "src", "main", "java", "com", "yantracharya", "anya")
        self.manifest_xml = os.path.join(self.repo_root, "anya-android", "app", "src", "main", "AndroidManifest.xml")
        
        self.clay_style_java = os.path.join(self.java_dir, "ClayStyle.java")
        self.yantra_logo_java = os.path.join(self.java_dir, "YantraLogoView.java")
        self.compliance_flow_java = os.path.join(self.java_dir, "ComplianceFlowView.java")
        self.live_agent_engine_java = os.path.join(self.java_dir, "LiveAgentEngine.java")
        self.voice_assistant_java = os.path.join(self.java_dir, "VoiceAssistantController.java")
        self.main_activity_java = os.path.join(self.java_dir, "MainActivity.java")
        self.dashboard_view_java = os.path.join(self.java_dir, "DashboardView.java")
        self.chat_view_java = os.path.join(self.java_dir, "ChatView.java")
        self.todo_view_java = os.path.join(self.java_dir, "TodoView.java")
        self.projects_view_java = os.path.join(self.java_dir, "ProjectsView.java")
        self.skills_view_java = os.path.join(self.java_dir, "SkillsView.java")
        self.profile_view_java = os.path.join(self.java_dir, "ProfileView.java")
        self.login_view_java = os.path.join(self.java_dir, "LoginView.java")
        self.bottom_nav_java = os.path.join(self.java_dir, "BottomNavBar.java")
        self.theme_java = os.path.join(self.java_dir, "Theme.java")
        self.local_storage_java = os.path.join(self.java_dir, "LocalStorage.java")

    def test_part1_clay_style_engine(self):
        self.assertTrue(os.path.exists(self.clay_style_java), "ClayStyle.java must exist")
        with open(self.clay_style_java, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("createClayCard", content, "ClayStyle must provide createClayCard")
        self.assertIn("createClayButton", content, "ClayStyle must provide createClayButton")
        self.assertIn("createClayOrb", content, "ClayStyle must provide createClayOrb")
        self.assertIn("applyClaySpringTouch", content, "ClayStyle must provide applyClaySpringTouch")
        self.assertIn("applyEntranceAnimation", content, "ClayStyle must provide applyEntranceAnimation")
        self.assertIn("OvershootInterpolator", content, "ClayStyle spring touch must use OvershootInterpolator")
        self.assertIn("0.93f", content, "ClayStyle spring touch must scale to 0.93f on action down")

        # Verify Theme.dpToPx float overload exists to prevent lossy conversion javac errors
        with open(self.theme_java, "r", encoding="utf-8") as f:
            theme_content = f.read()
        self.assertIn("dpToPx(Context context, float dp)", theme_content, "Theme must support float dp values")

    def test_part1_yantra_logo_view(self):
        self.assertTrue(os.path.exists(self.yantra_logo_java), "YantraLogoView.java must exist")
        with open(self.yantra_logo_java, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("extends View", content, "YantraLogoView must extend View")
        self.assertIn("ValueAnimator", content, "YantraLogoView must use ValueAnimator for continuous aura pulse")
        self.assertIn("onDraw", content, "YantraLogoView must implement onDraw")
        self.assertIn("RadialGradient", content, "YantraLogoView must use RadialGradient for central clay sphere highlight")

        # Verify logo view wired into LoginView and DashboardView
        with open(self.login_view_java, "r", encoding="utf-8") as f:
            login_content = f.read()
        self.assertIn("YantraLogoView", login_content, "LoginView must instantiate YantraLogoView emblem")

        with open(self.dashboard_view_java, "r", encoding="utf-8") as f:
            dash_content = f.read()
        self.assertIn("YantraLogoView", dash_content, "DashboardView must instantiate YantraLogoView emblem")

    def test_part2_compliance_flow_view(self):
        self.assertTrue(os.path.exists(self.compliance_flow_java), "ComplianceFlowView.java must exist")
        with open(self.compliance_flow_java, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("yantracharya_compliance", content, "ComplianceFlowView must use yantracharya_compliance SharedPreferences")
        self.assertIn("master_consent_granted_v1", content, "ComplianceFlowView must define master_consent_granted_v1 key")
        self.assertIn("terms_accepted_v1", content, "ComplianceFlowView must check terms acceptance")
        self.assertIn("security_acknowledged_v1", content, "ComplianceFlowView must check security acknowledgment")

        # Check 3 steps content
        self.assertIn("Data Sovereignty", content, "Step 1 must detail User Data Sovereignty")
        self.assertIn("Local-First", content, "Step 1 must detail Local-First Execution")
        self.assertIn("AES-256-GCM", content, "Step 2 must detail AES-256-GCM Keystore")
        self.assertIn("RFC 7636", content, "Step 2 must detail OAuth 2.0 PKCE RFC 7636")
        self.assertIn("HMAC-SHA256", content, "Step 2 must detail Lucky LAN HMAC-SHA256")
        self.assertIn("RECORD_AUDIO", content, "Step 3 must trigger RECORD_AUDIO permission")

        # Verify wired in MainActivity and ProfileView
        with open(self.main_activity_java, "r", encoding="utf-8") as f:
            main_content = f.read()
        self.assertIn("SCREEN_COMPLIANCE", main_content, "MainActivity must declare SCREEN_COMPLIANCE")
        self.assertIn("navigatePostAuth", main_content, "MainActivity must have navigatePostAuth routing")
        self.assertIn("ComplianceFlowView", main_content, "MainActivity must mount ComplianceFlowView")

        with open(self.profile_view_java, "r", encoding="utf-8") as f:
            profile_content = f.read()
        self.assertIn("onOpenComplianceReview", profile_content, "ProfileView must support onOpenComplianceReview")
        self.assertIn("Terms & Privacy Policy", profile_content, "ProfileView must list Terms & Privacy Policy")
        self.assertIn("Security Architecture", profile_content, "ProfileView must list Security Architecture")
        self.assertIn("Autonomous Master Consent", profile_content, "ProfileView must list Autonomous Master Consent")

    def test_part3_live_autonomous_engine_and_zero_simulation(self):
        self.assertTrue(os.path.exists(self.live_agent_engine_java), "LiveAgentEngine.java must exist")
        with open(self.live_agent_engine_java, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("executeCommand", content, "LiveAgentEngine must have executeCommand")
        self.assertIn("executeTierAAutonomous", content, "LiveAgentEngine must provide Tier A autonomous execution")
        self.assertIn("executeTierBLuckyLan", content, "LiveAgentEngine must provide Tier B Lucky LAN client")
        self.assertIn("executeTierCIntelligence", content, "LiveAgentEngine must provide Tier C intelligence synthesis")
        self.assertIn("https://en.wikipedia.org/api/rest_v1/page/summary/", content, "LiveAgentEngine must query live Wikipedia REST API")
        self.assertIn("BatteryManager", content, "LiveAgentEngine must read live battery telemetry")

        # Verify LocalStorage supports desktop host for Tier B LAN client
        with open(self.local_storage_java, "r", encoding="utf-8") as f:
            storage_content = f.read()
        self.assertIn("getDesktopHost", storage_content, "LocalStorage must provide getDesktopHost for LAN dispatch")

        # Verify zero [DEMO / SIMULATED] strings in ChatView
        with open(self.chat_view_java, "r", encoding="utf-8") as f:
            chat_content = f.read()

        self.assertNotIn("[DEMO / SIMULATED]", chat_content, "ChatView must have ZERO [DEMO / SIMULATED] badges")
        self.assertNotIn("I have prepared a simulated plan", chat_content, "ChatView must have ZERO simulated boilerplate")
        self.assertIn("AUTONOMOUS MODE", chat_content, "ChatView must display AUTONOMOUS MODE live pill")
        self.assertIn("LiveAgentEngine.getInstance", chat_content, "ChatView must execute via LiveAgentEngine")

        # Verify TodoView and ProjectsView have live status badges
        with open(self.todo_view_java, "r", encoding="utf-8") as f:
            todo_content = f.read()
        self.assertIn("AUTONOMOUS PRE-AUTHORIZED", todo_content, "TodoView must display AUTONOMOUS live badge")

        with open(self.projects_view_java, "r", encoding="utf-8") as f:
            projects_content = f.read()
        self.assertIn("AUTONOMOUS PRE-AUTHORIZED", projects_content, "ProjectsView must display AUTONOMOUS live badge")

        # Verify SkillsView live execution
        with open(self.skills_view_java, "r", encoding="utf-8") as f:
            skills_content = f.read()
        self.assertNotIn("simulateSkillExecution", skills_content, "SkillsView must not simulate skill execution")
        self.assertIn("executeSkillLive", skills_content, "SkillsView must execute skills live")

    def test_part4_voice_assistant_and_manifest_permissions(self):
        self.assertTrue(os.path.exists(self.voice_assistant_java), "VoiceAssistantController.java must exist")
        with open(self.voice_assistant_java, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("SpeechRecognizer", content, "VoiceAssistantController must use SpeechRecognizer")
        self.assertIn("TextToSpeech", content, "VoiceAssistantController must use TextToSpeech")
        self.assertIn("startListening", content, "VoiceAssistantController must implement startListening")
        self.assertIn("LiveAgentEngine.getInstance(appContext).executeCommand", content, "VoiceAssistantController must execute commands via LiveAgentEngine")

        # Verify AndroidManifest.xml permissions
        with open(self.manifest_xml, "r", encoding="utf-8") as f:
            manifest_content = f.read()
        self.assertIn("android.permission.RECORD_AUDIO", manifest_content, "Manifest must declare RECORD_AUDIO")
        self.assertIn("android.permission.INTERNET", manifest_content, "Manifest must declare INTERNET")

        # Verify Dashboard hero voice button and Chat mic orb
        with open(self.dashboard_view_java, "r", encoding="utf-8") as f:
            dash_content = f.read()
        self.assertIn("VoiceAssistantController", dash_content, "DashboardView must wire VoiceAssistantController")
        self.assertIn("Tap to Speak", dash_content, "DashboardView must feature Voice Assistant Hero Card")

        with open(self.chat_view_java, "r", encoding="utf-8") as f:
            chat_content = f.read()
        self.assertIn("VoiceAssistantController", chat_content, "ChatView must wire VoiceAssistantController")
        self.assertIn("createClayOrb", chat_content, "ChatView must use ClayStyle orb for Mic button")

        # Verify BottomNavBar Claymorphism
        with open(self.bottom_nav_java, "r", encoding="utf-8") as f:
            nav_content = f.read()
        self.assertIn("ClayStyle.createClayCard", nav_content, "BottomNavBar must use ClayStyle for elevated background and pills")
        self.assertIn("ClayStyle.applyClaySpringTouch", nav_content, "BottomNavBar must use ClayStyle spring touch physics")

if __name__ == "__main__":
    unittest.main()
