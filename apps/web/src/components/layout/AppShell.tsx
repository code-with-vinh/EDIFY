"use client";

import { Badge, Button, ConfigProvider, Drawer, Layout, Menu, Space, Tag, Typography } from "antd";
import type { MenuProps } from "antd";
import { ChevronDown, Crown, LogIn, LogOut, Menu as MenuIcon } from "lucide-react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useCallback, useEffect, useLayoutEffect, useRef, useState, type ReactNode } from "react";

import { BrandLogo } from "@/components/brand/BrandLogo";
import { clearSession, getStoredRoles, getStoredToken } from "@/lib/auth";
import { edifyTheme } from "@/lib/brand-theme";
import { getRankingSummary } from "@/lib/ranking-api";

const { Header, Content } = Layout;

function navDropdownLabel(label: string) {
  return (
    <span className="edify-nav-dropdown-label">
      {label}
      <ChevronDown aria-hidden="true" size={14} strokeWidth={2.4} />
    </span>
  );
}

const learnItems = [
  { key: "/vocabulary", label: <Link href="/vocabulary">Vocabulary</Link> },
  { key: "/grammar", label: <Link href="/grammar">Grammar</Link> },
  { key: "/listening", label: <Link href="/listening">Listening</Link> },
  { key: "/reading", label: <Link href="/reading">Reading</Link> },
  { key: "/quiz", label: <Link href="/quiz">Quiz</Link> },
] satisfies NonNullable<MenuProps["items"]>;

function buildLearnerItems(friendRequestCount: number) {
  return [
    { key: "/dashboard", label: <Link href="/dashboard">Dashboard</Link> },
    {
      key: "learn",
      label: navDropdownLabel("  Study"),
      children: learnItems,
    },
    {
      key: "/friends",
      label: (
        <Link href="/friends">
          <Badge count={friendRequestCount} size="small" offset={[8, -2]}>
            Friends
          </Badge>
        </Link>
      ),
    },
    {
      key: "learner-tools",
      label: navDropdownLabel("My learning"),
      children: [
        // { key: "/vocabulary-review", label: <Link href="/vocabulary-review">Vocabulary review</Link> },
        { key: "/progress", label: <Link href="/progress">Progress</Link> },
        { key: "/leaderboard", label: <Link href="/leaderboard">Leaderboard</Link> },
        { key: "/achievements", label: <Link href="/achievements">Achievements</Link> },
        { key: "/bookmarks", label: <Link href="/bookmarks">Bookmarks</Link> },
        { key: "/avatar", label: <Link href="/avatar">Character</Link> },
        { key: "/preferences", label: <Link href="/preferences">Edit profile</Link> },
        { key: "/account/subscription", label: <Link href="/account/subscription">My Premium</Link> },
      ],
    },
  ] satisfies NonNullable<MenuProps["items"]>;
}

function getClientRoleSnapshot() {
  return `${getStoredToken() ? "signed-in" : "guest"}:${getStoredRoles().join("|")}`;
}

function getServerRoleSnapshot() {
  return "guest:";
}

export function AppShell({
  children,
  contentClassName,
  headerExtra,
}: {
  children: ReactNode;
  contentClassName?: string;
  headerExtra?: ReactNode;
}) {
  const pathname = usePathname();
  const router = useRouter();
  const navWrapRef = useRef<HTMLDivElement | null>(null);
  const [navHighlight, setNavHighlight] = useState({ left: 0, top: 0, width: 0, height: 0, visible: false });
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const [sessionSnapshot, setSessionSnapshot] = useState(getServerRoleSnapshot);
  const [friendRequestCount, setFriendRequestCount] = useState(0);
  const [sessionState, roleList = ""] = sessionSnapshot.split(":");
  const roles = roleList.split("|");
  const isLearner = roles.includes("STUDENT");
  const canAccessStaff = roles.includes("STAFF") || roles.includes("ADMIN");
  const canAccessAdmin = roles.includes("ADMIN");
  const isSignedIn = sessionState === "signed-in";
  const showPremiumCta = !canAccessStaff && (isLearner || !isSignedIn);
  const learnerMenuItems = isLearner ? buildLearnerItems(friendRequestCount) : [];

  const items: NonNullable<MenuProps["items"]> = [];
  if (isLearner) {
    items.push(...learnerMenuItems);
  }
  if (canAccessStaff) {
    const managementItems: NonNullable<MenuProps["items"]> = canAccessAdmin
      ? [
          { key: "/admin/reports", label: <Link href="/admin/reports">Reports</Link> },
          { key: "/admin/content", label: <Link href="/admin/content">Pending review</Link> },
          { key: "/admin/avatar-items", label: <Link href="/admin/avatar-items">Avatar items</Link> },
          { key: "/admin/placement", label: <Link href="/admin/placement">Placement bank</Link> },
          { key: "/admin/payments", label: <Link href="/admin/payments">Payments</Link> },
        ]
      : [
          { key: "/admin/content/import", label: <Link href="/admin/content/import">Import content</Link> },
          { key: "/admin/content/import/jobs", label: <Link href="/admin/content/import/jobs">Import history</Link> },
          { key: "/admin/content", label: <Link href="/admin/content">Drafts</Link> },
          { key: "/admin/avatar-items", label: <Link href="/admin/avatar-items">Avatar items</Link> },
          { key: "/admin/placement", label: <Link href="/admin/placement">Placement bank</Link> },
        ];

    items.push(...managementItems);
  }
  const selectedKey =
    ["/admin/content/import/jobs", "/admin/content/import", "/admin/avatar-items", "/admin/placement", "/admin/payments", "/admin/reports", "/admin/content", "/account/subscription", "/subscription"]
      .concat(
        learnerMenuItems.flatMap((item) =>
          item && "children" in item && item.children ? item.children.map((child) => String(child?.key)) : [String(item?.key)],
        ),
      )
      .filter((key) => key !== "undefined")
      .sort((a, b) => b.length - a.length)
      .find((key) => pathname === key || pathname.startsWith(`${key}/`)) ?? pathname;

  const roleLabel = canAccessAdmin ? "Admin" : canAccessStaff ? "Staff" : isLearner ? "Learner" : "Guest";
  const mobileItems: NonNullable<MenuProps["items"]> = [...items];

  if (showPremiumCta && !mobileItems.some((item) => item?.key === "/subscription")) {
    mobileItems.push({ key: "/subscription", label: <Link href="/subscription">Premium</Link> });
  }
  if (!isSignedIn) {
    mobileItems.push({ key: "/login", label: <Link href="/login">Login</Link> });
  } else {
    mobileItems.push({ key: "__logout", label: "Logout" });
  }

  const moveHighlightTo = useCallback((element: Element | null) => {
    const wrapper = navWrapRef.current;
    if (!wrapper || !(element instanceof HTMLElement)) {
      setNavHighlight((current) => ({ ...current, visible: false }));
      return;
    }

    const wrapRect = wrapper.getBoundingClientRect();
    const rect = element.getBoundingClientRect();
    setNavHighlight({
      left: rect.left - wrapRect.left,
      top: rect.top - wrapRect.top,
      width: rect.width,
      height: rect.height,
      visible: true,
    });
  }, []);

  const moveHighlightToActive = useCallback(() => {
    const wrapper = navWrapRef.current;
    if (!wrapper) {
      return;
    }

    moveHighlightTo(
      wrapper.querySelector(".ant-menu-item-selected, .ant-menu-submenu-selected > .ant-menu-submenu-title"),
    );
  }, [moveHighlightTo]);

  useLayoutEffect(() => {
    const timeoutId = window.setTimeout(moveHighlightToActive, 0);
    window.addEventListener("resize", moveHighlightToActive);
    return () => {
      window.clearTimeout(timeoutId);
      window.removeEventListener("resize", moveHighlightToActive);
    };
  }, [moveHighlightToActive, selectedKey, items.length]);

  useEffect(() => {
    const syncSession = () => {
      setSessionSnapshot(getClientRoleSnapshot());
    };
    const syncTimer = window.setTimeout(syncSession, 0);

    window.addEventListener("storage", syncSession);
    window.addEventListener("edify-session-change", syncSession);
    const channel = typeof BroadcastChannel !== "undefined" ? new BroadcastChannel("edify-session") : null;
    channel?.addEventListener("message", syncSession);

    return () => {
      window.clearTimeout(syncTimer);
      window.removeEventListener("storage", syncSession);
      window.removeEventListener("edify-session-change", syncSession);
      channel?.removeEventListener("message", syncSession);
      channel?.close();
    };
  }, []);

  useEffect(() => {
    if (!isSignedIn || !isLearner) {
      return;
    }

    let active = true;
    const refreshCount = () => {
      const token = getStoredToken();
      if (!token) {
        setFriendRequestCount(0);
        return;
      }
      getRankingSummary(token)
        .then((summary) => {
          if (active) {
            setFriendRequestCount(summary.friendRequestCount);
          }
        })
        .catch(() => {
          if (active) {
            setFriendRequestCount(0);
          }
        });
    };

    refreshCount();
    window.addEventListener("edify-friend-requests-change", refreshCount);
    return () => {
      active = false;
      window.removeEventListener("edify-friend-requests-change", refreshCount);
    };
  }, [isLearner, isSignedIn, sessionSnapshot]);

  function logout() {
    clearSession();
    router.push("/login");
  }

  return (
    <ConfigProvider theme={edifyTheme}>
      <Layout className="edify-shell">
        <Header className="edify-top-nav">
          <Link href={isLearner ? "/dashboard" : canAccessStaff ? "/admin/content" : "/"} className="edify-brand">
            <BrandLogo />
            <Typography.Text strong>EDIFY</Typography.Text>
          </Link>
          <Button
            className="edify-mobile-nav-toggle"
            aria-label="Open navigation"
            icon={<MenuIcon size={18} />}
            onClick={() => setMobileNavOpen(true)}
          />
          <div
            ref={navWrapRef}
            className="edify-nav-highlight-wrap"
            onMouseOver={(event) => {
              const target = (event.target as HTMLElement).closest(".ant-menu-item, .ant-menu-submenu-title");
              if (target) {
                moveHighlightTo(target);
              }
            }}
            onMouseLeave={moveHighlightToActive}
            onFocusCapture={(event) => {
              const target = (event.target as HTMLElement).closest(".ant-menu-item, .ant-menu-submenu-title");
              if (target) {
                moveHighlightTo(target);
              }
            }}
            onBlurCapture={moveHighlightToActive}
          >
            <span
              aria-hidden="true"
              className="edify-nav-cursor"
              style={{
                transform: `translate(${navHighlight.left}px, ${navHighlight.top}px)`,
                width: navHighlight.width,
                height: navHighlight.height,
                opacity: navHighlight.visible ? 1 : 0,
              }}
            />
            <Menu
              className="edify-menu"
              mode="horizontal"
              items={items}
              selectedKeys={[selectedKey]}
            />
          </div>
          <Space className="edify-actions" size={10}>
            {headerExtra ? <span className="edify-header-extra">{headerExtra}</span> : null}
            <Tag className="edify-role-tag">{roleLabel}</Tag>
            {showPremiumCta ? (
              <Link href="/subscription">
                <Button type="primary" icon={<Crown size={16} />}>
                  Premium
                </Button>
              </Link>
            ) : null}
            {!isSignedIn ? (
              <Link href="/login">
                <Button icon={<LogIn size={16} />}>Login</Button>
              </Link>
            ) : (
              <Button icon={<LogOut size={16} />} onClick={logout}>
                Logout
              </Button>
            )}
          </Space>
        </Header>
        <Drawer
          title="EDIFY"
          placement="right"
          open={mobileNavOpen}
          onClose={() => setMobileNavOpen(false)}
          size="default"
        >
          <Menu
            mode="inline"
            items={mobileItems}
            selectedKeys={[selectedKey]}
            onClick={({ key }) => {
              if (key === "__logout") {
                logout();
              }
              setMobileNavOpen(false);
            }}
          />
        </Drawer>
        <Content className={contentClassName ? `edify-content ${contentClassName}` : "edify-content"}>
          {children}
        </Content>
      </Layout>
    </ConfigProvider>
  );
}
