package com.yantracharya.anya;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Local storage manager using SharedPreferences and JSON for offline demo persistence.
 */
public class LocalStorage {
    private static final String PREF_NAME = "yantracharya_demo_prefs";
    private static final String KEY_LOGGED_IN = "key_logged_in";
    private static final String KEY_USER_NAME = "key_user_name";
    private static final String KEY_USER_EMAIL = "key_user_email";
    private static final String KEY_TASKS = "key_tasks";
    private static final String KEY_PROJECTS = "key_projects";
    private static final String KEY_SKILLS = "key_skills";

    private static final String KEY_AUTH_PROVIDER = "key_auth_provider";
    private static final String KEY_DESKTOP_HOST = "key_desktop_host";

    private final SharedPreferences prefs;

    public LocalStorage(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        seedDefaultDataIfNeeded();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED_IN, true); // default true for instant exploration
    }

    public void setLoggedIn(boolean loggedIn) {
        prefs.edit().putBoolean(KEY_LOGGED_IN, loggedIn).apply();
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "Lucky Raj");
    }

    public void setUserName(String name) {
        prefs.edit().putString(KEY_USER_NAME, name).apply();
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "luckyraj@example.com");
    }

    public void setUserEmail(String email) {
        prefs.edit().putString(KEY_USER_EMAIL, email).apply();
    }

    public String getAuthProvider() {
        return prefs.getString(KEY_AUTH_PROVIDER, "DEMO");
    }

    public void setAuthProvider(String provider) {
        prefs.edit().putString(KEY_AUTH_PROVIDER, provider).apply();
    }

    public String getDesktopHost() {
        return prefs.getString(KEY_DESKTOP_HOST, "");
    }

    public void setDesktopHost(String host) {
        prefs.edit().putString(KEY_DESKTOP_HOST, host).apply();
    }

    public void seedDefaultDataIfNeeded() {
        if (!prefs.contains(KEY_TASKS)) {
            try {
                JSONArray tasks = new JSONArray();
                tasks.put(createTaskObj("1", "Finish AI research report", "High", "Due today", "Todo"));
                tasks.put(createTaskObj("2", "Build Yantracharya UI", "Medium", "Due tomorrow", "In Progress"));
                tasks.put(createTaskObj("3", "Read 3 research papers", "Low", "No due date", "Todo"));
                tasks.put(createTaskObj("4", "Workout", "Low", "Due tomorrow", "Todo"));
                tasks.put(createTaskObj("5", "Prepare presentation", "High", "Due Sep 25", "Todo"));
                prefs.edit().putString(KEY_TASKS, tasks.toString()).apply();
            } catch (Exception ignored) {}
        }

        if (!prefs.contains(KEY_PROJECTS)) {
            try {
                JSONArray projects = new JSONArray();
                projects.put(createProjectObj("1", "Research AI inference papers", "Weekly • Mon, 10:00 AM", "Lucky", "Demo", true));
                projects.put(createProjectObj("2", "Prepare project report", "Daily • 7:00 PM", "Anya", "Demo", true));
                projects.put(createProjectObj("3", "Monitor system health", "Daily • 9:00 AM", "Lucky", "Local", false));
                projects.put(createProjectObj("4", "Study ML models", "Weekly • Fri, 4:00 PM", "Anya", "Demo", true));
                prefs.edit().putString(KEY_PROJECTS, projects.toString()).apply();
            } catch (Exception ignored) {}
        }

        if (!prefs.contains(KEY_SKILLS)) {
            try {
                JSONArray skills = new JSONArray();
                skills.put(createSkillObj("1", "Web Research", "Find and summarize information", "Search -> Summarize -> Report"));
                skills.put(createSkillObj("2", "Code Analysis", "Analyze code and find improvements", "Lint -> Analyze -> Fix"));
                skills.put(createSkillObj("3", "Document Summarizer", "Summarize long documents", "Read -> Outline -> Summarize"));
                skills.put(createSkillObj("4", "Image Analysis", "Analyze images and describe", "Scan -> Detect -> Caption"));
                prefs.edit().putString(KEY_SKILLS, skills.toString()).apply();
            } catch (Exception ignored) {}
        }
    }

    private JSONObject createTaskObj(String id, String title, String priority, String dueDate, String status) throws Exception {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("title", title);
        obj.put("priority", priority);
        obj.put("dueDate", dueDate);
        obj.put("status", status);
        return obj;
    }

    private JSONObject createProjectObj(String id, String title, String schedule, String agent, String label, boolean enabled) throws Exception {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("title", title);
        obj.put("schedule", schedule);
        obj.put("agent", agent);
        obj.put("label", label);
        obj.put("enabled", enabled);
        return obj;
    }

    private JSONObject createSkillObj(String id, String name, String description, String action) throws Exception {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("name", name);
        obj.put("description", description);
        obj.put("action", action);
        return obj;
    }

    public String getTasksJson() {
        return prefs.getString(KEY_TASKS, "[]");
    }

    public void saveTasksJson(String json) {
        prefs.edit().putString(KEY_TASKS, json).apply();
    }

    public String getProjectsJson() {
        return prefs.getString(KEY_PROJECTS, "[]");
    }

    public void saveProjectsJson(String json) {
        prefs.edit().putString(KEY_PROJECTS, json).apply();
    }

    public String getSkillsJson() {
        return prefs.getString(KEY_SKILLS, "[]");
    }

    public void saveSkillsJson(String json) {
        prefs.edit().putString(KEY_SKILLS, json).apply();
    }
}
