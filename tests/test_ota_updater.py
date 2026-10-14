import os
import re
import unittest

class TestOtaUpdaterStructure(unittest.TestCase):
    def setUp(self):
        self.repo_root = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
        self.build_gradle = os.path.join(self.repo_root, "anya-android", "app", "build.gradle")
        self.workflow_yml = os.path.join(self.repo_root, ".github", "workflows", "android.yml")
        self.manifest_xml = os.path.join(self.repo_root, "anya-android", "app", "src", "main", "AndroidManifest.xml")
        self.file_provider_java = os.path.join(self.repo_root, "anya-android", "app", "src", "main", "java", "com", "yantracharya", "anya", "ApkFileProvider.java")
        self.update_service_java = os.path.join(self.repo_root, "anya-android", "app", "src", "main", "java", "com", "yantracharya", "anya", "AppUpdateService.java")
        self.main_activity_java = os.path.join(self.repo_root, "anya-android", "app", "src", "main", "java", "com", "yantracharya", "anya", "MainActivity.java")
        self.login_view_java = os.path.join(self.repo_root, "anya-android", "app", "src", "main", "java", "com", "yantracharya", "anya", "LoginView.java")
        self.dashboard_view_java = os.path.join(self.repo_root, "anya-android", "app", "src", "main", "java", "com", "yantracharya", "anya", "DashboardView.java")
        self.profile_view_java = os.path.join(self.repo_root, "anya-android", "app", "src", "main", "java", "com", "yantracharya", "anya", "ProfileView.java")

    def test_build_gradle_dynamic_version_and_commit(self):
        self.assertTrue(os.path.exists(self.build_gradle), "build.gradle must exist")
        with open(self.build_gradle, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("GITHUB_RUN_NUMBER", content, "build.gradle must check GITHUB_RUN_NUMBER")
        self.assertIn("versionCode computeVersionCode", content, "build.gradle must use dynamic computeVersionCode")
        self.assertIn("GIT_COMMIT_SHA", content, "build.gradle must expose GIT_COMMIT_SHA")
        self.assertIn("GITHUB_REPO", content, "build.gradle must expose GITHUB_REPO")
        self.assertIn("luckyraj45002-prog/Yantracharya", content, "build.gradle must set GITHUB_REPO to luckyraj45002-prog/Yantracharya")

    def test_ci_workflow_rolling_release(self):
        self.assertTrue(os.path.exists(self.workflow_yml), "android.yml must exist")
        with open(self.workflow_yml, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("contents: write", content, "android.yml must include contents: write permission")
        self.assertIn("GIT_COMMIT_SHA: ${{ github.sha }}", content, "android.yml must inject GIT_COMMIT_SHA")
        self.assertIn("Publish rolling debug release", content, "android.yml must contain rolling release step")
        self.assertIn("latest-debug", content, "android.yml must publish to latest-debug release")
        self.assertIn("gh release upload latest-debug", content, "android.yml must upload to latest-debug")
        self.assertIn("--clobber", content, "android.yml must upload with --clobber")

    def test_manifest_permission_and_provider(self):
        self.assertTrue(os.path.exists(self.manifest_xml), "AndroidManifest.xml must exist")
        with open(self.manifest_xml, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("android.permission.REQUEST_INSTALL_PACKAGES", content, "Manifest must declare REQUEST_INSTALL_PACKAGES")
        self.assertIn("ApkFileProvider", content, "Manifest must register ApkFileProvider")
        self.assertIn("${applicationId}.apkprovider", content, "Manifest must register authority ${applicationId}.apkprovider")

    def test_apk_file_provider_implementation(self):
        self.assertTrue(os.path.exists(self.file_provider_java), "ApkFileProvider.java must exist")
        with open(self.file_provider_java, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("extends ContentProvider", content, "ApkFileProvider must extend ContentProvider")
        self.assertIn("application/vnd.android.package-archive", content, "ApkFileProvider must return APK mime type")
        self.assertIn("ParcelFileDescriptor.MODE_READ_ONLY", content, "ApkFileProvider must open read-only descriptor")
        self.assertIn("getCanonicalPath", content, "ApkFileProvider must enforce canonical path traversal protection")

    def test_app_update_service_implementation(self):
        self.assertTrue(os.path.exists(self.update_service_java), "AppUpdateService.java must exist")
        with open(self.update_service_java, "r", encoding="utf-8") as f:
            content = f.read()

        self.assertIn("latest-debug", content, "AppUpdateService must reference latest-debug release")
        self.assertIn("canRequestPackageInstalls", content, "AppUpdateService must check canRequestPackageInstalls")
        self.assertIn("ACTION_MANAGE_UNKNOWN_APP_SOURCES", content, "AppUpdateService must open unknown app sources settings")
        self.assertIn("openConnectionWithRedirects", content, "AppUpdateService must handle redirects")
        self.assertIn("FLAG_GRANT_READ_URI_PERMISSION", content, "AppUpdateService must grant URI read permission")

    def test_ui_wiring(self):
        with open(self.main_activity_java, "r", encoding="utf-8") as f:
            main_content = f.read()
        self.assertIn("AppUpdateService.getInstance().checkForUpdate", main_content, "MainActivity must trigger background update check")

        with open(self.login_view_java, "r", encoding="utf-8") as f:
            login_content = f.read()
        self.assertIn("Check for Update", login_content, "LoginView must have visible update action")

        with open(self.dashboard_view_java, "r", encoding="utf-8") as f:
            dash_content = f.read()
        self.assertIn("AppUpdateService.getInstance().checkForUpdate", dash_content, "DashboardView must trigger update check")

        with open(self.profile_view_java, "r", encoding="utf-8") as f:
            prof_content = f.read()
        self.assertIn("Check for Updates", prof_content, "ProfileView must have visible update action")

if __name__ == "__main__":
    unittest.main()
