const { createApp, nextTick } = window.Vue;

const STORAGE_KEY = "yac-read-state-v3";

const TAB_META = {
    chats: { eyebrow: "Мессенджер", title: "Чаты" },
    contacts: { eyebrow: "Люди", title: "Контакты" },
    groups: { eyebrow: "Сообщества", title: "Группы" },
    profile: { eyebrow: "Аккаунт", title: "Профиль" }
};

function loadReadState() {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        return raw ? JSON.parse(raw) : {};
    } catch (error) {
        console.warn("Unable to load read state", error);
        return {};
    }
}

function persistReadState(readState) {
    try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(readState));
    } catch (error) {
        console.warn("Unable to persist read state", error);
    }
}

function getReadBucket(readState, userId) {
    const key = String(userId);
    if (!readState[key]) {
        readState[key] = { private: {}, group: {} };
    }
    if (!readState[key].private) {
        readState[key].private = {};
    }
    if (!readState[key].group) {
        readState[key].group = {};
    }
    return readState[key];
}

function buildNetworkErrorMessage(path) {
    if (window.location.protocol !== "http:" && window.location.protocol !== "https:") {
        return "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0441\u0432\u044f\u0437\u0430\u0442\u044c\u0441\u044f \u0441 \u0441\u0435\u0440\u0432\u0435\u0440\u043e\u043c. \u041e\u0442\u043a\u0440\u043e\u0439\u0442\u0435 \u0438\u043d\u0442\u0435\u0440\u0444\u0435\u0439\u0441 \u0447\u0435\u0440\u0435\u0437 \u0437\u0430\u043f\u0443\u0449\u0435\u043d\u043d\u043e\u0435 Spring Boot \u043f\u0440\u0438\u043b\u043e\u0436\u0435\u043d\u0438\u0435.";
    }

    let targetOrigin = window.location.origin;
    try {
        targetOrigin = new URL(path, window.location.href).origin;
    } catch (error) {
        targetOrigin = window.location.origin;
    }

    return `\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0441\u0432\u044f\u0437\u0430\u0442\u044c\u0441\u044f \u0441 \u0441\u0435\u0440\u0432\u0435\u0440\u043e\u043c ${targetOrigin}. \u041f\u0440\u043e\u0432\u0435\u0440\u044c\u0442\u0435, \u0447\u0442\u043e Spring Boot \u0437\u0430\u043f\u0443\u0449\u0435\u043d \u0438 \u0441\u0442\u0440\u0430\u043d\u0438\u0446\u0430 \u043e\u0442\u043a\u0440\u044b\u0442\u0430 \u0441 \u0442\u043e\u0433\u043e \u0436\u0435 \u0430\u0434\u0440\u0435\u0441\u0430.`;
}

async function api(path, options = {}) {
    const headers = Object.assign({}, options.headers || {});
    if (options.body && !headers["Content-Type"]) {
        headers["Content-Type"] = "application/json";
    }

    let response;
    try {
        response = await fetch(path, Object.assign({}, options, { headers }));
    } catch (error) {
        throw new Error(buildNetworkErrorMessage(path));
    }

    if (response.status === 204) {
        return null;
    }

    const text = await response.text();
    let payload = null;

    if (text) {
        try {
            payload = JSON.parse(text);
        } catch (error) {
            payload = text;
        }
    }

    if (!response.ok) {
        const message = payload && payload.message
            ? payload.message
            : (typeof payload === "string" && payload.trim() ? payload : "Ошибка запроса");
        throw new Error(message);
    }

    return payload;
}

function getInitials(value) {
    const parts = String(value || "")
        .trim()
        .split(/\s+/)
        .filter(Boolean)
        .slice(0, 2);

    if (!parts.length) {
        return "YA";
    }

    return parts.map((part) => part.charAt(0).toUpperCase()).join("");
}

function formatDate(value) {
    return new Date(value).toLocaleString("ru-RU");
}

function formatCompactDate(value) {
    return new Date(value).toLocaleDateString("ru-RU", {
        day: "2-digit",
        month: "short",
        year: "numeric"
    });
}

function formatTimeLabel(value) {
    if (!value) {
        return "";
    }

    const date = new Date(value);
    const now = new Date();

    if (date.toDateString() === now.toDateString()) {
        return date.toLocaleTimeString("ru-RU", {
            hour: "2-digit",
            minute: "2-digit"
        });
    }

    if (date.getFullYear() === now.getFullYear()) {
        return date.toLocaleDateString("ru-RU", {
            day: "2-digit",
            month: "short"
        });
    }

    return date.toLocaleDateString("ru-RU", {
        day: "2-digit",
        month: "short",
        year: "2-digit"
    });
}

const appTemplate = `
<div class="shell">
    <aside class="rail">
        <div class="brand">
            <div class="brand-mark">YC</div>
            <div class="brand-copy">
                <span class="eyebrow inverse">Java messenger</span>
                <strong>Yet Another Chat</strong>
            </div>
        </div>

        <nav class="rail-nav" aria-label="Главная навигация">
            <button
                v-for="item in navItems"
                :key="item.id"
                type="button"
                class="rail-tab"
                :class="{ active: activeTab === item.id }"
                @click="setActiveTab(item.id)"
            >
                <span class="rail-icon">{{ item.icon }}</span>
                <span class="rail-label">{{ item.label }}</span>
                <span v-if="item.count > 0" class="rail-count">{{ item.count }}</span>
            </button>
        </nav>

        <div class="rail-footer">
            <button
                type="button"
                class="rail-user"
                :class="{ active: activeTab === 'profile' }"
                @click="setActiveTab('profile')"
            >
                <span class="avatar avatar-small rail-avatar">{{ getInitials(activeUser ? activeUser.displayName : 'YA') }}</span>
                <div class="rail-user-copy">
                    <strong>{{ activeUser ? activeUser.displayName : 'Нет профиля' }}</strong>
                    <span>{{ activeUser ? '@' + activeUser.username : '@guest' }}</span>
                </div>
            </button>
        </div>
    </aside>

    <section class="sidebar">
        <header class="sidebar-head">
            <div>
                <p class="eyebrow">{{ activeTabMeta.eyebrow }}</p>
                <h1>{{ activeTabMeta.title }}</h1>
            </div>
        </header>

        <div class="sidebar-body">
            <template v-if="activeTab === 'chats'">
                <section class="surface hero-card">
                    <div>
                        <p class="eyebrow">Активный профиль</p>
                        <h2>{{ activeUser ? activeUser.displayName : 'Выберите профиль' }}</h2>
                        <p class="muted hero-note" v-if="activeUser">
                            @{{ activeUser.username }} · {{ privateChats.length }} чатов · {{ myGroups.length }} групп
                        </p>
                    </div>
                    <button type="button" class="secondary-button" @click="setActiveTab(activeUser ? 'contacts' : 'profile')">
                        Новый диалог
                    </button>
                </section>

                <section class="surface list-section">
                    <div class="section-head">
                        <h2>Личные чаты</h2>
                        <button type="button" class="ghost-button light" @click="onRefreshPrivateChats">Обновить</button>
                    </div>
                    <div class="scroll-pane">
                        <div v-if="!privateChats.length" class="empty-card">Чатов пока нет</div>

                        <article
                            v-for="chat in privateChats"
                            :key="chat.id"
                            class="thread-card"
                            :class="{ active: isConversationActive('private', chat.id) }"
                        >
                            <button type="button" class="thread-main" @click="openPrivateChat(chat)">
                                <span class="avatar">{{ getInitials(chat.otherDisplayName) }}</span>
                                <span class="thread-copy">
                                    <span class="thread-line">
                                        <strong>{{ chat.otherDisplayName }}</strong>
                                        <span v-if="isConversationUnread('private', chat)" class="thread-badge unread">new</span>
                                        <span v-if="chat.latestMessageAt" class="thread-time">{{ formatTimeLabel(chat.latestMessageAt) }}</span>
                                    </span>
                                    <span class="thread-subtitle">@{{ chat.otherUsername }}</span>
                                    <span class="thread-meta">{{ buildPrivatePreview(chat) }}</span>
                                </span>
                            </button>
                        </article>
                    </div>
                </section>
            </template>

            <template v-else-if="activeTab === 'contacts'">
                <section class="surface list-section fill">
                    <div class="section-head">
                        <h2>Контакты</h2>
                        <button type="button" class="ghost-button light" @click="onSearchUsers">Обновить</button>
                    </div>

                    <form class="inline-form" @submit.prevent="onSearchUsers">
                        <input v-model.trim="userQuery" type="text" placeholder="Имя или username">
                        <button type="submit" class="secondary-button">Найти</button>
                    </form>

                    <div class="scroll-pane">
                        <div v-if="!visibleContacts.length" class="empty-card">Никого не найдено</div>

                        <article v-for="user in visibleContacts" :key="user.id" class="thread-card">
                            <div class="thread-main static">
                                <span class="avatar">{{ getInitials(user.displayName) }}</span>
                                <span class="thread-copy">
                                    <span class="thread-line">
                                        <strong>{{ user.displayName }}</strong>
                                        <span class="thread-badge member">контакт</span>
                                    </span>
                                    <span class="thread-subtitle">@{{ user.username }}</span>
                                    <span class="thread-meta">Создан {{ formatCompactDate(user.createdAt) }}</span>
                                </span>
                            </div>
                            <div class="thread-actions">
                                <button type="button" @click="startPrivateChat(user.id)">Написать</button>
                            </div>
                        </article>
                    </div>
                </section>
            </template>

            <template v-else-if="activeTab === 'groups'">
                <section class="surface list-section fill">
                    <div class="section-head">
                        <h2>Группы</h2>
                        <button type="button" class="ghost-button light" @click="onRefreshGroups">Обновить</button>
                    </div>

                    <div class="mode-toggle">
                        <button
                            type="button"
                            class="mode-pill"
                            :class="{ active: groupMode === 'mine' }"
                            @click="showMyGroups"
                        >
                            Мои группы
                        </button>
                        <button
                            type="button"
                            class="mode-pill"
                            :class="{ active: groupMode === 'discover' }"
                            @click="onShowDiscoverGroups"
                        >
                            Обзор
                        </button>
                    </div>

                    <form v-if="groupMode === 'discover'" class="inline-form" @submit.prevent="onSearchDiscoverGroups">
                        <input v-model.trim="groupQuery" type="text" placeholder="Найти группу">
                        <button type="submit" class="secondary-button">Искать</button>
                    </form>

                    <div class="scroll-pane">
                        <div v-if="!visibleGroups.length" class="empty-card">
                            {{ groupMode === 'mine' ? 'У вас пока нет групп' : 'Группы не найдены' }}
                        </div>

                        <article
                            v-for="group in visibleGroups"
                            :key="group.id"
                            class="thread-card"
                            :class="{ active: isConversationActive('group', group.id) }"
                        >
                            <button type="button" class="thread-main" @click="openGroup(group)">
                                <span class="avatar">{{ getInitials(group.name) }}</span>
                                <span class="thread-copy">
                                    <span class="thread-line">
                                        <strong>{{ group.name }}</strong>
                                        <span v-if="group.ownedByCurrentUser" class="thread-badge owner">owner</span>
                                        <span v-else-if="group.joined" class="thread-badge member">member</span>
                                        <span v-if="isConversationUnread('group', group)" class="thread-badge unread">new</span>
                                        <span v-if="group.latestMessageAt" class="thread-time">{{ formatTimeLabel(group.latestMessageAt) }}</span>
                                    </span>
                                    <span class="thread-subtitle">{{ group.description }}</span>
                                    <span class="thread-meta">{{ buildGroupMeta(group) }}</span>
                                </span>
                            </button>
                            <div class="thread-actions">
                                <button type="button" @click="openGroup(group)">Открыть</button>
                                <button v-if="!group.joined" type="button" class="ghost-button light small" @click="joinGroup(group)">Вступить</button>
                                <button
                                    v-else-if="!group.ownedByCurrentUser"
                                    type="button"
                                    class="ghost-button danger small"
                                    @click="exitGroup(group)"
                                >
                                    Выйти
                                </button>
                            </div>
                        </article>
                    </div>
                </section>

                <section class="surface form-section">
                    <div class="section-head">
                        <h2>Создать группу</h2>
                    </div>
                    <form class="stacked-form" @submit.prevent="createGroup">
                        <input v-model.trim="groupForm.name" type="text" placeholder="Название группы" required>
                        <textarea v-model.trim="groupForm.description" placeholder="Короткое описание" required></textarea>
                        <button type="submit">Создать группу</button>
                    </form>
                </section>
            </template>

            <template v-else>
                <section class="surface profile-card">
                    <div class="profile-hero">
                        <span class="avatar avatar-large">{{ getInitials(activeUser ? activeUser.displayName : 'YA') }}</span>
                        <div>
                            <p class="eyebrow">Текущий профиль</p>
                            <h2>{{ activeUser ? activeUser.displayName : 'Профиль не выбран' }}</h2>
                            <p class="muted">{{ activeUser ? '@' + activeUser.username : '@guest' }}</p>
                        </div>
                    </div>

                    <div class="stats-grid">
                        <div class="stat-card">
                            <span>Личные чаты</span>
                            <strong>{{ privateChats.length }}</strong>
                        </div>
                        <div class="stat-card">
                            <span>Группы</span>
                            <strong>{{ myGroups.length }}</strong>
                        </div>
                        <div class="stat-card wide">
                            <span>Создан</span>
                            <strong>{{ activeUser ? formatCompactDate(activeUser.createdAt) : '—' }}</strong>
                        </div>
                    </div>
                </section>

                <section class="surface form-section">
                    <div class="section-head">
                        <h2>Сменить пользователя</h2>
                    </div>
                    <select :value="activeUserId || ''" @change="switchActiveUser($event.target.value)">
                        <option v-if="!users.length" value="">Нет пользователей</option>
                        <option v-for="user in users" :key="user.id" :value="user.id">
                            {{ user.displayName }} · @{{ user.username }}
                        </option>
                    </select>
                </section>

                <section class="surface form-section">
                    <div class="section-head">
                        <h2>Изменить имя</h2>
                    </div>
                    <form class="stacked-form" @submit.prevent="updateProfile">
                        <input
                            v-model.trim="profileDisplayName"
                            type="text"
                            placeholder="Новое отображаемое имя"
                            :disabled="!activeUser"
                            required
                        >
                        <button type="submit" :disabled="!activeUser">Сохранить имя</button>
                    </form>
                </section>

                <section class="surface form-section">
                    <div class="section-head">
                        <h2>Создать пользователя</h2>
                    </div>
                    <form class="stacked-form" @submit.prevent="createUser">
                        <input v-model.trim="createUserForm.username" type="text" placeholder="username" required>
                        <input v-model.trim="createUserForm.displayName" type="text" placeholder="Отображаемое имя" required>
                        <button type="submit">Создать пользователя</button>
                    </form>
                </section>
            </template>
        </div>
    </section>

    <main class="stage">
        <section class="conversation">
            <header class="conversation-head">
                <div class="conversation-persona">
                    <span class="avatar avatar-large">{{ conversationAvatar }}</span>
                    <div>
                        <p class="eyebrow">{{ conversationType }}</p>
                        <h2>{{ conversationTitle }}</h2>
                        <p v-if="conversationSubtitle" class="muted">{{ conversationSubtitle }}</p>
                    </div>
                </div>
                <span v-if="activeConversation" class="status-pill">{{ conversationBadge }}</span>
            </header>

            <div ref="messageList" class="message-scroll">
                <div v-if="!activeConversation" class="empty-stage">
                    Выберите чат
                </div>
                <div v-else-if="!messages.length" class="empty-stage">
                    Сообщений пока нет
                </div>
                <article
                    v-for="message in messages"
                    :key="message.id"
                    class="message-bubble"
                    :class="{ mine: activeUser && message.senderId === activeUser.id }"
                >
                    <div class="message-headline">
                        <strong>{{ message.senderDisplayName }}</strong>
                        <span>{{ formatDate(message.sentAt) }}</span>
                    </div>
                    <p>{{ message.content }}</p>
                </article>
            </div>

            <form class="composer" @submit.prevent="sendMessage">
                <textarea
                    ref="composerInput"
                    v-model="messageDraft"
                    rows="1"
                    :placeholder="messagePlaceholder"
                    :disabled="!canCompose"
                    @keydown.enter.exact.prevent="sendMessage"
                ></textarea>
                <button type="submit" :disabled="!canCompose || !messageDraft.trim()">Отправить</button>
            </form>
        </section>

        <aside class="details">
            <div v-if="!activeConversation" class="details-empty">Выберите чат</div>

            <template v-else>
                <section class="surface details-card">
                    <div class="details-hero">
                        <span class="avatar avatar-large">{{ conversationAvatar }}</span>
                        <div>
                            <p class="eyebrow">{{ currentGroup ? 'Группа' : 'Контакт' }}</p>
                            <h3>{{ conversationTitle }}</h3>
                            <p v-if="detailsSubtitle" class="muted">{{ detailsSubtitle }}</p>
                        </div>
                    </div>

                    <div class="meta-wrap">
                        <span class="meta-chip">Создан {{ detailsCreatedAt }}</span>
                        <span v-if="currentGroup" class="meta-chip">{{ currentGroup.memberCount }} участников</span>
                        <span v-if="currentGroup" class="meta-chip">Владелец {{ currentGroup.ownerDisplayName }}</span>
                        <span v-if="currentPrivateChat" class="meta-chip">@{{ currentPrivateChat.otherUsername }}</span>
                    </div>

                    <div v-if="currentGroup" class="details-actions">
                        <button v-if="!currentGroup.joined" type="button" @click="joinGroup(currentGroup)">Вступить</button>
                        <button
                            v-else-if="currentGroup.ownedByCurrentUser"
                            type="button"
                            class="ghost-button light"
                            @click="exitGroup(currentGroup)"
                        >
                            {{ ownerLeaveLabel }}
                        </button>
                        <button
                            v-else
                            type="button"
                            class="ghost-button light"
                            @click="exitGroup(currentGroup)"
                        >
                            Выйти из группы
                        </button>
                        <button
                            v-if="currentGroup.ownedByCurrentUser"
                            type="button"
                            class="ghost-button danger"
                            @click="deleteCurrentGroup"
                        >
                            Удалить группу
                        </button>
                    </div>
                </section>

                <section v-if="currentGroup" class="surface details-card grow">
                    <div class="section-head">
                        <h3>Участники</h3>
                        <span class="meta-chip counter">{{ groupMembers.length }}</span>
                    </div>

                    <div class="member-list">
                        <div v-if="!groupMembers.length" class="empty-card">Список участников пуст</div>

                        <div v-for="member in groupMembers" :key="member.id" class="member-row">
                            <div class="member-main">
                                <span class="avatar avatar-small">{{ getInitials(member.displayName) }}</span>
                                <div class="member-copy">
                                    <div class="member-line">
                                        <strong>{{ member.displayName }}</strong>
                                        <span v-if="member.owner" class="thread-badge owner">owner</span>
                                    </div>
                                    <span class="thread-subtitle">@{{ member.username }}</span>
                                    <span class="thread-meta">В группе с {{ formatCompactDate(member.joinedAt) }}</span>
                                </div>
                            </div>
                            <button
                                v-if="currentGroup.ownedByCurrentUser && !member.owner"
                                type="button"
                                class="ghost-button danger small"
                                @click="removeMember(member)"
                            >
                                Удалить
                            </button>
                        </div>
                    </div>
                </section>

                <section v-if="currentGroup && currentGroup.ownedByCurrentUser" class="surface details-card">
                    <div class="section-head">
                        <h3>Добавить участника</h3>
                    </div>

                    <form class="stacked-form compact-form" @submit.prevent="addMemberToCurrentGroup">
                        <select v-model="inviteUserId">
                            <option value="">Выберите пользователя</option>
                            <option v-for="user in inviteCandidates" :key="user.id" :value="String(user.id)">
                                {{ user.displayName }} · @{{ user.username }}
                            </option>
                        </select>
                        <button type="submit" :disabled="!inviteCandidates.length || !inviteUserId">Добавить в группу</button>
                    </form>
                </section>
            </template>
        </aside>
    </main>

    <transition name="toast">
        <div v-if="toast" class="toast" :class="'toast-' + toast.type">{{ toast.message }}</div>
    </transition>
</div>
`;

createApp({
    template: appTemplate,

    data() {
        return {
            activeTab: "chats",
            activeUserId: null,
            users: [],
            userQuery: "",
            userResults: [],
            privateChats: [],
            myGroups: [],
            visibleGroups: [],
            groupMode: "mine",
            groupQuery: "",
            activeConversation: null,
            groupMembers: [],
            messages: [],
            messageDraft: "",
            profileDisplayName: "",
            inviteUserId: "",
            createUserForm: {
                username: "",
                displayName: ""
            },
            groupForm: {
                name: "",
                description: ""
            },
            readState: loadReadState(),
            toast: null,
            toastTimerId: 0
        };
    },

    computed: {
        activeUser() {
            return this.users.find((user) => user.id === Number(this.activeUserId)) || null;
        },

        activeTabMeta() {
            return TAB_META[this.activeTab];
        },

        navItems() {
            return [
                { id: "chats", icon: "DM", label: "Чаты", count: this.unreadPrivateCount },
                { id: "contacts", icon: "PE", label: "Люди", count: 0 },
                { id: "groups", icon: "GR", label: "Группы", count: this.unreadGroupCount }
            ];
        },

        unreadPrivateCount() {
            return this.privateChats.filter((chat) => this.isConversationUnread("private", chat)).length;
        },

        unreadGroupCount() {
            return this.myGroups.filter((group) => this.isConversationUnread("group", group)).length;
        },

        visibleContacts() {
            return this.userResults.filter((user) => !this.activeUser || user.id !== this.activeUser.id);
        },

        currentPrivateChat() {
            return this.activeConversation && this.activeConversation.kind === "private"
                ? this.activeConversation.chat
                : null;
        },

        currentGroup() {
            return this.activeConversation && this.activeConversation.kind === "group"
                ? this.activeConversation.group
                : null;
        },

        conversationType() {
            if (!this.activeConversation) {
                return "Чат";
            }
            return this.currentGroup ? "Групповой чат" : "Личный чат";
        },

        conversationTitle() {
            if (!this.activeConversation) {
                return "Ничего не выбрано";
            }
            return this.currentGroup ? this.currentGroup.name : this.currentPrivateChat.otherDisplayName;
        },

        conversationSubtitle() {
            if (!this.activeConversation) {
                return "";
            }
            if (this.currentGroup) {
                return this.currentGroup.description;
            }
            return "@" + this.currentPrivateChat.otherUsername;
        },

        conversationAvatar() {
            if (!this.activeConversation) {
                return "YA";
            }
            return this.currentGroup
                ? getInitials(this.currentGroup.name)
                : getInitials(this.currentPrivateChat.otherDisplayName);
        },

        conversationBadge() {
            if (!this.activeConversation) {
                return "";
            }
            if (this.currentGroup) {
                if (this.currentGroup.ownedByCurrentUser) {
                    return "владелец";
                }
                return this.currentGroup.joined ? "участник" : "обзор";
            }
            return "@" + this.currentPrivateChat.otherUsername;
        },

        canCompose() {
            if (!this.activeConversation || !this.activeUser) {
                return false;
            }
            return !this.currentGroup || this.currentGroup.joined;
        },

        messagePlaceholder() {
            if (!this.activeConversation) {
                return "Сначала выберите чат";
            }
            if (this.currentGroup && !this.currentGroup.joined) {
                return "Сначала вступите в группу";
            }
            return this.currentGroup ? "Сообщение для группы" : "Напишите сообщение";
        },

        detailsSubtitle() {
            if (!this.activeConversation) {
                return "";
            }
            if (this.currentGroup) {
                return this.currentGroup.description;
            }
            return "@" + this.currentPrivateChat.otherUsername;
        },

        detailsCreatedAt() {
            if (!this.activeConversation) {
                return "";
            }
            const createdAt = this.currentGroup ? this.currentGroup.createdAt : this.currentPrivateChat.createdAt;
            return formatCompactDate(createdAt);
        },

        inviteCandidates() {
            if (!this.currentGroup) {
                return [];
            }
            const memberIds = new Set(this.groupMembers.map((member) => member.id));
            return this.users.filter((user) => !memberIds.has(user.id));
        },

        ownerLeaveLabel() {
            if (!this.currentGroup) {
                return "Выйти";
            }
            return this.currentGroup.memberCount > 1
                ? "Выйти и передать группу"
                : "Выйти и закрыть группу";
        }
    },

    watch: {
        messageDraft() {
            this.autoResizeComposer();
        }
    },

    methods: {
        getInitials,
        formatDate,
        formatCompactDate,
        formatTimeLabel,

        setStatus(message, type = "info") {
            if (!message) {
                return;
            }

            window.clearTimeout(this.toastTimerId);
            this.toast = { message, type };
            this.toastTimerId = window.setTimeout(() => {
                this.toast = null;
            }, type === "error" ? 4200 : 2600);
        },

        handleError(error) {
            console.error(error);
            this.setStatus(error && error.message ? error.message : "Что-то пошло не так", "error");
        },

        getReadMessageId(kind, conversationId) {
            if (!this.activeUser) {
                return 0;
            }
            const bucket = getReadBucket(this.readState, this.activeUser.id);
            return Number(bucket[kind][String(conversationId)] || 0);
        },

        isConversationUnread(kind, item) {
            if (!item || typeof item.latestMessageId !== "number" || !item.latestMessageId) {
                return false;
            }
            return item.latestMessageId > this.getReadMessageId(kind, item.id);
        },

        markConversationRead(kind, conversationId, messageId) {
            if (!this.activeUser || !messageId) {
                return;
            }

            const bucket = getReadBucket(this.readState, this.activeUser.id);
            const key = String(conversationId);
            if (Number(bucket[kind][key] || 0) >= Number(messageId)) {
                return;
            }

            bucket[kind][key] = Number(messageId);
            persistReadState(this.readState);
        },

        isConversationActive(kind, id) {
            return Boolean(this.activeConversation && this.activeConversation.kind === kind && this.activeConversation.id === id);
        },

        buildPrivatePreview(chat) {
            if (!chat.latestMessagePreview) {
                return "Переписка ещё не началась";
            }
            return `${chat.latestMessageSenderDisplayName}: ${chat.latestMessagePreview}`;
        },

        buildGroupMeta(group) {
            const ownerName = group.ownerDisplayName ? ` · ${group.ownerDisplayName}` : "";
            if (!group.latestMessagePreview) {
                return `${group.memberCount} участников${ownerName}`;
            }
            return `${group.memberCount} участников${ownerName} · ${group.latestMessageSenderDisplayName}: ${group.latestMessagePreview}`;
        },

        setActiveTab(tab) {
            this.activeTab = tab;
        },

        ensureActiveUser() {
            if (this.activeUser) {
                return this.activeUser;
            }
            this.setActiveTab("profile");
            this.setStatus("Сначала выберите активного пользователя", "error");
            return null;
        },

        async bootstrap() {
            try {
                await this.loadUsers();
                await this.searchUsers();
                await this.loadPrivateChats();
                await this.refreshGroups();
            } catch (error) {
                this.handleError(error);
            } finally {
                this.autoResizeComposer();
            }
        },

        async loadUsers() {
            const users = await api("/api/users");
            this.users = Array.isArray(users) ? users : [];

            if (this.activeUserId && !this.users.some((user) => user.id === Number(this.activeUserId))) {
                this.activeUserId = null;
            }

            if (!this.activeUserId && this.users.length) {
                this.activeUserId = this.users[0].id;
            }

            this.profileDisplayName = this.activeUser ? this.activeUser.displayName : "";
        },

        async searchUsers() {
            const query = this.userQuery ? `?query=${encodeURIComponent(this.userQuery)}` : "";
            const users = await api(`/api/users${query}`);
            this.userResults = Array.isArray(users) ? users : [];
        },

        async loadPrivateChats() {
            if (!this.activeUser) {
                this.privateChats = [];
                return;
            }

            const chats = await api(`/api/private-chats?userId=${this.activeUser.id}`);
            this.privateChats = Array.isArray(chats) ? chats : [];

            if (this.currentPrivateChat) {
                const updated = this.privateChats.find((chat) => chat.id === this.currentPrivateChat.id);
                if (updated) {
                    this.activeConversation = { kind: "private", id: updated.id, chat: updated };
                } else {
                    this.clearConversation();
                }
            }
        },

        async refreshGroups() {
            if (!this.activeUser) {
                this.myGroups = [];
                this.visibleGroups = [];
                return;
            }

            const myGroups = await api(`/api/users/${this.activeUser.id}/groups`);
            this.myGroups = Array.isArray(myGroups) ? myGroups : [];

            if (this.groupMode === "mine") {
                this.visibleGroups = this.myGroups.slice();
            } else {
                await this.searchDiscoverGroups();
            }

            if (this.currentGroup) {
                const updated = this.findGroupById(this.currentGroup.id);
                if (updated) {
                    this.activeConversation = { kind: "group", id: updated.id, group: updated };
                }
            }
        },

        async searchDiscoverGroups() {
            if (!this.activeUser) {
                this.visibleGroups = [];
                return;
            }

            const query = encodeURIComponent(this.groupQuery || "");
            const groups = await api(`/api/groups?query=${query}&userId=${this.activeUser.id}`);
            this.visibleGroups = Array.isArray(groups) ? groups : [];

            if (this.currentGroup) {
                const updated = this.findGroupById(this.currentGroup.id);
                if (updated) {
                    this.activeConversation = { kind: "group", id: updated.id, group: updated };
                }
            }
        },

        showMyGroups() {
            this.groupMode = "mine";
            this.visibleGroups = this.myGroups.slice();
        },

        async onSearchUsers() {
            try {
                await this.searchUsers();
            } catch (error) {
                this.handleError(error);
            }
        },

        async onRefreshPrivateChats() {
            try {
                await this.loadPrivateChats();
            } catch (error) {
                this.handleError(error);
            }
        },

        async onRefreshGroups() {
            try {
                await this.refreshGroups();
            } catch (error) {
                this.handleError(error);
            }
        },

        async onSearchDiscoverGroups() {
            try {
                await this.searchDiscoverGroups();
            } catch (error) {
                this.handleError(error);
            }
        },

        async showDiscoverGroups() {
            this.groupMode = "discover";
            try {
                await this.searchDiscoverGroups();
            } catch (error) {
                this.handleError(error);
            }
        },

        async onShowDiscoverGroups() {
            await this.showDiscoverGroups();
        },

        async switchActiveUser(nextUserId) {
            this.activeUserId = nextUserId ? Number(nextUserId) : null;
            this.profileDisplayName = this.activeUser ? this.activeUser.displayName : "";
            this.clearConversation();

            try {
                await Promise.all([
                    this.searchUsers(),
                    this.loadPrivateChats(),
                    this.refreshGroups()
                ]);
            } catch (error) {
                this.handleError(error);
            }
        },

        findGroupById(groupId) {
            return this.myGroups.find((group) => group.id === groupId)
                || this.visibleGroups.find((group) => group.id === groupId)
                || null;
        },

        clearConversation() {
            this.activeConversation = null;
            this.groupMembers = [];
            this.messages = [];
            this.messageDraft = "";
            this.inviteUserId = "";
        },

        async openPrivateChat(chat) {
            this.activeConversation = { kind: "private", id: chat.id, chat };
            this.groupMembers = [];
            this.inviteUserId = "";
            try {
                await this.loadMessages();
            } catch (error) {
                this.handleError(error);
            }
        },

        async startPrivateChat(otherUserId) {
            const activeUser = this.ensureActiveUser();
            if (!activeUser) {
                return;
            }

            try {
                const chat = await api("/api/private-chats", {
                    method: "POST",
                    body: JSON.stringify({
                        firstUserId: activeUser.id,
                        secondUserId: otherUserId
                    })
                });

                await this.loadPrivateChats();
                const targetChat = this.privateChats.find((item) => item.id === chat.id) || chat;
                this.setActiveTab("chats");
                await this.openPrivateChat(targetChat);
            } catch (error) {
                this.handleError(error);
            }
        },

        async openGroup(group) {
            this.activeConversation = { kind: "group", id: group.id, group };
            this.inviteUserId = "";
            try {
                await Promise.all([
                    this.loadMessages(),
                    this.loadGroupMembers(group.id)
                ]);
            } catch (error) {
                this.handleError(error);
            }
        },

        async loadGroupMembers(groupId) {
            const members = await api(`/api/groups/${groupId}/members`);
            this.groupMembers = Array.isArray(members) ? members : [];
            const updated = this.findGroupById(groupId);
            if (updated) {
                updated.memberCount = this.groupMembers.length;
                if (this.currentGroup && this.currentGroup.id === groupId) {
                    this.activeConversation = { kind: "group", id: updated.id, group: updated };
                }
            }
        },

        async loadMessages() {
            if (!this.activeConversation) {
                this.messages = [];
                return;
            }

            const path = this.currentGroup
                ? `/api/groups/${this.activeConversation.id}/messages`
                : `/api/private-chats/${this.activeConversation.id}/messages`;

            const messages = await api(path);
            this.messages = Array.isArray(messages) ? messages : [];

            const lastMessage = this.messages.length ? this.messages[this.messages.length - 1] : null;
            if (lastMessage) {
                this.markConversationRead(this.currentGroup ? "group" : "private", this.activeConversation.id, lastMessage.id);
            }

            await nextTick();
            this.scrollMessagesToBottom();
        },

        scrollMessagesToBottom() {
            const node = this.$refs.messageList;
            if (!node) {
                return;
            }
            node.scrollTop = node.scrollHeight;
        },

        autoResizeComposer() {
            nextTick(() => {
                const input = this.$refs.composerInput;
                if (!input) {
                    return;
                }
                input.style.height = "auto";
                const nextHeight = Math.min(input.scrollHeight, 168);
                input.style.height = `${Math.max(nextHeight, 56)}px`;
            });
        },

        async sendMessage() {
            const activeUser = this.ensureActiveUser();
            if (!activeUser || !this.activeConversation || !this.messageDraft.trim()) {
                return;
            }

            if (this.currentGroup && !this.currentGroup.joined) {
                this.setStatus("Сначала вступите в группу", "error");
                return;
            }

            const path = this.currentGroup
                ? `/api/groups/${this.activeConversation.id}/messages`
                : `/api/private-chats/${this.activeConversation.id}/messages`;

            try {
                await api(path, {
                    method: "POST",
                    body: JSON.stringify({
                        senderId: activeUser.id,
                        content: this.messageDraft.trim()
                    })
                });

                this.messageDraft = "";
                await this.loadMessages();

                if (this.currentGroup) {
                    await this.refreshGroups();
                } else {
                    await this.loadPrivateChats();
                }
            } catch (error) {
                this.handleError(error);
            }
        },

        async joinGroup(group) {
            const activeUser = this.ensureActiveUser();
            if (!activeUser) {
                return;
            }

            try {
                await api(`/api/groups/${group.id}/members`, {
                    method: "POST",
                    body: JSON.stringify({ userId: activeUser.id })
                });

                await this.refreshGroups();
                if (this.currentGroup && this.currentGroup.id === group.id) {
                    const updated = this.findGroupById(group.id);
                    if (updated) {
                        this.activeConversation = { kind: "group", id: updated.id, group: updated };
                    }
                    await Promise.all([
                        this.loadGroupMembers(group.id),
                        this.loadMessages()
                    ]);
                }
                this.setStatus("Вы вступили в группу", "success");
            } catch (error) {
                this.handleError(error);
            }
        },

        async exitGroup(group) {
            const activeUser = this.ensureActiveUser();
            if (!activeUser) {
                return;
            }

            const question = group.ownedByCurrentUser
                ? (group.memberCount > 1
                    ? "Выйти из группы и передать владельца следующему участнику?"
                    : "Выйти из группы? Группа будет закрыта.")
                : "Выйти из группы?";

            if (!window.confirm(question)) {
                return;
            }

            try {
                await api(`/api/groups/${group.id}/members/${activeUser.id}?actorId=${activeUser.id}`, {
                    method: "DELETE"
                });

                if (this.currentGroup && this.currentGroup.id === group.id) {
                    this.clearConversation();
                }

                await this.refreshGroups();
                this.setStatus("Вы вышли из группы", "success");
            } catch (error) {
                this.handleError(error);
            }
        },

        async deleteCurrentGroup() {
            const activeUser = this.ensureActiveUser();
            if (!activeUser || !this.currentGroup) {
                return;
            }

            if (!window.confirm(`Удалить группу "${this.currentGroup.name}" целиком?`)) {
                return;
            }

            try {
                await api(`/api/groups/${this.currentGroup.id}?actorId=${activeUser.id}`, {
                    method: "DELETE"
                });

                this.clearConversation();
                await this.refreshGroups();
                this.setStatus("Группа удалена", "success");
            } catch (error) {
                this.handleError(error);
            }
        },

        async addMemberToCurrentGroup() {
            const activeUser = this.ensureActiveUser();
            if (!activeUser || !this.currentGroup || !this.inviteUserId) {
                return;
            }

            try {
                await api(`/api/groups/${this.currentGroup.id}/members/add`, {
                    method: "POST",
                    body: JSON.stringify({
                        ownerId: activeUser.id,
                        userId: Number(this.inviteUserId)
                    })
                });

                this.inviteUserId = "";
                await Promise.all([
                    this.refreshGroups(),
                    this.loadGroupMembers(this.currentGroup.id)
                ]);
                this.setStatus("Участник добавлен", "success");
            } catch (error) {
                this.handleError(error);
            }
        },

        async removeMember(member) {
            const activeUser = this.ensureActiveUser();
            if (!activeUser || !this.currentGroup) {
                return;
            }

            if (!window.confirm(`Удалить ${member.displayName} из группы?`)) {
                return;
            }

            try {
                await api(`/api/groups/${this.currentGroup.id}/members/${member.id}?actorId=${activeUser.id}`, {
                    method: "DELETE"
                });

                await Promise.all([
                    this.refreshGroups(),
                    this.loadGroupMembers(this.currentGroup.id)
                ]);
                this.setStatus("Участник удалён", "success");
            } catch (error) {
                this.handleError(error);
            }
        },

        async createUser() {
            try {
                const user = await api("/api/users", {
                    method: "POST",
                    body: JSON.stringify({
                        username: this.createUserForm.username,
                        displayName: this.createUserForm.displayName
                    })
                });

                this.createUserForm.username = "";
                this.createUserForm.displayName = "";
                await this.loadUsers();
                this.activeUserId = user.id;
                this.profileDisplayName = user.displayName;
                this.clearConversation();
                await Promise.all([
                    this.searchUsers(),
                    this.loadPrivateChats(),
                    this.refreshGroups()
                ]);
                this.setActiveTab("profile");
                this.setStatus("Пользователь создан", "success");
            } catch (error) {
                this.handleError(error);
            }
        },

        async updateProfile() {
            const activeUser = this.ensureActiveUser();
            if (!activeUser) {
                return;
            }

            try {
                await api(`/api/users/${activeUser.id}`, {
                    method: "PATCH",
                    body: JSON.stringify({ displayName: this.profileDisplayName })
                });

                await this.loadUsers();
                await Promise.all([
                    this.searchUsers(),
                    this.loadPrivateChats(),
                    this.refreshGroups()
                ]);

                if (this.activeConversation) {
                    await this.loadMessages();
                }

                this.setStatus("Имя обновлено", "success");
            } catch (error) {
                this.handleError(error);
            }
        },

        async createGroup() {
            const activeUser = this.ensureActiveUser();
            if (!activeUser) {
                return;
            }

            try {
                const group = await api("/api/groups", {
                    method: "POST",
                    body: JSON.stringify({
                        name: this.groupForm.name,
                        description: this.groupForm.description,
                        ownerId: activeUser.id
                    })
                });

                this.groupForm.name = "";
                this.groupForm.description = "";
                this.groupMode = "mine";
                await this.refreshGroups();
                this.setActiveTab("groups");
                const targetGroup = this.findGroupById(group.id) || group;
                await this.openGroup(targetGroup);
                this.setStatus("Группа создана", "success");
            } catch (error) {
                this.handleError(error);
            }
        }
    },

    mounted() {
        this.bootstrap();
        window.addEventListener("resize", this.autoResizeComposer);
    },

    beforeUnmount() {
        window.removeEventListener("resize", this.autoResizeComposer);
        window.clearTimeout(this.toastTimerId);
    }
}).mount("#app");
