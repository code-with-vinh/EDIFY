import { apiRequest } from "./api";

export type FriendshipStatus = "PENDING" | "ACCEPTED" | "DECLINED" | "CANCELLED" | "REMOVED";

export type LearnerPublicProfile = {
  userId: string;
  displayName: string;
  username: string;
  avatarUrl: string | null;
  level: string | null;
  learningSummary: string | null;
  relationshipStatus: FriendshipStatus | null;
};

export type FriendRequest = {
  id: number;
  requester: LearnerPublicProfile;
  receiver: LearnerPublicProfile;
  status: FriendshipStatus;
  requestedAt: string;
  respondedAt: string | null;
  removedAt: string | null;
};

export type FriendProfile = LearnerPublicProfile & {
  friendsSince: string | null;
};

export function searchLearners(token: string, query: string) {
  const params = new URLSearchParams({ query });
  return apiRequest<LearnerPublicProfile[]>(`/api/v1/users/search?${params.toString()}`, { token });
}

export function sendFriendRequest(token: string, receiverId: string) {
  return apiRequest<FriendRequest>("/api/v1/me/friends/requests", {
    method: "POST",
    token,
    body: { receiverId },
  });
}

export function getFriends(token: string) {
  return apiRequest<FriendProfile[]>("/api/v1/me/friends", { token });
}

export function getReceivedFriendRequests(token: string) {
  return apiRequest<FriendRequest[]>("/api/v1/me/friends/requests/received", { token });
}

export function getSentFriendRequests(token: string) {
  return apiRequest<FriendRequest[]>("/api/v1/me/friends/requests/sent", { token });
}

export function acceptFriendRequest(token: string, requestId: number) {
  return apiRequest<FriendRequest>(`/api/v1/me/friends/requests/${requestId}/accept`, { method: "POST", token });
}

export function declineFriendRequest(token: string, requestId: number) {
  return apiRequest<FriendRequest>(`/api/v1/me/friends/requests/${requestId}/decline`, { method: "POST", token });
}

export function cancelFriendRequest(token: string, requestId: number) {
  return apiRequest<FriendRequest>(`/api/v1/me/friends/requests/${requestId}/cancel`, { method: "POST", token });
}

export function removeFriend(token: string, friendUserId: string) {
  return apiRequest<void>(`/api/v1/me/friends/${friendUserId}`, { method: "DELETE", token });
}
