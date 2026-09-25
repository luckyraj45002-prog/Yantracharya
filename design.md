# Design Specification: Yantracharya Android App Shell

Visual Source of Truth: `design/mockups/app-shell-v1.png`

---

## 1. Visual Theme & Color Palette

The interface implements a sleek, high-tech dark theme inspired by cybernetic consoles and modern agentic workspaces.

| Role | Color Code | Usage |
|---|---|---|
| Background Base | `#090D16` | Main window background, splash foundation |
| Background Surface | `#131926` | Card backgrounds, search inputs, bottom navigation |
| Card Elevated Surface | `#1A2234` | Nested cards, dialog backgrounds, input fields |
| Card Border | `#232F48` | Subtle high-contrast dividers and card outlines |
| Lucky Accent (Cyan/Blue) | `#00D2FF` / `#3B82F6` | Lucky Agent card, user chat bubbles, active icons |
| Anya Accent (Purple/Violet)| `#9D4EDD` / `#8B5CF6` | Anya Agent card, assistant avatar, voice listening aura |
| Emerald Green | `#10B981` | Demo Mode active badge, completed tasks, success |
| Warning Amber | `#F59E0B` | Medium priority tasks, demo status warnings |
| Danger / Red | `#EF4444` | High priority tasks, sign out button, disconnected indicators |
| Text Primary | `#FFFFFF` | Primary headers, active labels, body chat text |
| Text Secondary | `#8F9CAE` | Subtitles, timestamps, placeholders, inactive tabs |

---

## 2. 13 Mockup Screen Areas & Layout Specifications

### 1. Splash Screen
- **Background**: Deep gradient `#090D16` with ambient glowing aura.
- **Branding**: Stylized Yantracharya delta/polygon brand icon (32dp margin).
- **Typography**: "YANTRACHARYA" in bold uppercase tracking, subtitle "Your AI Workspace", and agent descriptor "Lucky • Anya".
- **Footer**: Animated loading progress indicator with "Loading...".

### 2. Google Login (Supabase Auth Placeholder)
- **Top Icon**: Glowing brand emblem.
- **Header**: "YANTRACHARYA", "Sign in to continue".
- **Primary CTA**: "Continue with Google" (white pill button with Google logo). Clicking informs user: *Auth is queued for Phase 11 configuration; proceed in Demo Mode*.
- **Divider**: "or" horizontal separator.
- **Secondary CTA**: "Continue with Email" (dark bordered card button).
- **Demo CTA**: "Continue in Demo Mode" (prominent high-contrast option for P10).
- **Footer**: "Your data is secured with Supabase" with wave contour accent.

### 3. Main Dashboard / Home
- **Top Bar**: App logo, "Yantracharya" branding, user avatar profile icon.
- **User Greeting**: "Hello, Lucky Raj" (`luckyraj@example.com`), adjacent to a glowing pill badge: `[🟢 Demo Mode | Not connected to real]`.
- **Agent Selection Cards (Side-by-Side)**:
  - **Lucky Card**: Cyan neon border, Desktop/Hardware/Inference subtitle, robot icon. Tap navigates to Lucky Chat.
  - **Anya Card**: Purple neon border, Mobile/Phone/Smart Home subtitle, mobile agent icon. Tap navigates to Anya Chat.
- **Quick Actions (2x2 Grid)**:
  - `[New Task]` -> Navigates to To-Do with create trigger.
  - `[New Project]` -> Navigates to Scheduled Projects.
  - `[Add Skill]` -> Opens Add Skill modal.
  - `[Open Chat]` -> Prompts or opens Anya/Lucky chat.
- **Recent Activity Feed**:
  - Item 1: `Research AI papers (Scheduled Project)` • Today, 10:00 AM
  - Item 2: `Build app prototype (To-Do)` • Today, 9:30 AM
  - Item 3: `Added skill: Web Research` • Yesterday, 7:45 PM
- **Bottom Navigation Bar**: Persistent 5 tabs: [Home, To-Do, Projects, Skills, Profile].

### 4. Lucky Chat (Demo)
- **Header**: `<` Back button, Lucky Desktop Agent icon, "Lucky", subtitle "Desktop Agent", 3-dots menu.
- **Notice Banner**: `⚠️ Demo mode — not connected to a device`.
- **Message Stream**:
  - User messages: Right-aligned blue bubble `#2563EB`.
  - Lucky messages: Left-aligned dark card `#1A2234` with robot avatar. Includes markdown-style bullet points and distinct `[DEMO / SIMULATED]` badge.
  - Typing indicator: Three animated pulsing dots with "Lucky is typing...".
- **Input Dock**: Rounded text field ("Type a message..."), tap-to-speak Mic button, Send button.

### 5. Anya Chat (Demo)
- **Header**: `<` Back button, Anya Mobile Agent icon, "Anya", subtitle "Mobile Agent", 3-dots menu.
- **Notice Banner**: `⚠️ Demo mode — not connected to a physical phone`.
- **Message Stream**:
  - Interactive simulated conversational turns with `[DEMO / SIMULATED]` tags.
- **Input Dock**: Integrated text input, voice capture trigger, send button.

### 6. To-Do Management
- **Header**: Title "To-Do", view toggle icon.
- **Filter Chips**: Horizontal scroll row: [All (active), Todo, In Progress, Completed].
- **Search Bar**: Input field with search magnifier icon and "Search tasks...".
- **Task Items**: Priority colored dot (Red=High, Amber=Medium, Gray=Low), title, due date subtitle, tap checkbox to toggle completion.
- **FAB**: Floating `+` button in bottom-right corner to add new tasks.

### 7. Scheduled Projects
- **Header**: Title "Scheduled Projects", `+` create button.
- **Filter Chips**: [All, Demo, Local, Connected].
- **Project Cards**: Title, schedule recurrence (`Weekly • Mon, 10:00 AM`, `Daily • 7:00 PM`), agent assignment badge (`🤖 Lucky • Demo`, `🤖 Anya • Demo`), and interactive enable/disable Switch toggle.

### 8. Skills Management
- **Header**: Title "Skills", `+` add skill button.
- **Skill Cards**: Title (e.g. `Web Research`, `Code Analysis`), description, [Try] simulated action button, and [Delete] action icon.
- **Try Behavior**: Triggers simulated execution toast/dialog showing deterministic mock tool output.

### 9. Add Skill (Modal Dialog)
- **Header**: "Add New Skill", close `X` button.
- **Form Fields**:
  - Skill Name * (e.g., "Web Research")
  - Description * (multiline description)
  - Action (optional) (e.g., "Search -> Summarize -> Report")
- **Action**: "Save Skill" full-width purple gradient button.

### 10. Profile & Settings
- **User Card**: Profile picture avatar, "Lucky Raj", `luckyraj@example.com`.
- **Session Indicators**:
  - Google Account (`>`)
  - Supabase Session (`🟢 Active / Demo Mode`)
- **Settings Options**: Account Settings, App Settings, Help & Support.
- **Sign Out**: Red accent button `[🚪 Sign Out]` which returns user to Login Screen.

### 11. Voice Input Flow (Interactive Overlay / States)
- Step 1: Idle mic button ("Tap the mic to speak").
- Step 2: Active listening state ("Listening..." with pulsating purple waveform ring).
- Step 3: Transcription bubble ("Add a new task to my list" with green checkmark).
- Step 4: Text auto-injected into input bar ready for submission.

### 12. Connection / Device Status Indicators
- Status Banner: `ℹ️ Demo Mode — Not connected to real devices`.
- Device Row 1: `Lucky (Desktop) — Not connected`.
- Device Row 2: `Anya (Phone) — Not connected`.

### 13. Login Session (Top Bar State)
- Persistent top-bar element with user avatar, name, email, and quick demo sign-out shortcut.
