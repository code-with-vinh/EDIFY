package com.edify.api.friendship;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.friendship.dto.FriendProfileResponse;
import com.edify.api.friendship.dto.FriendRequestResponse;
import com.edify.api.friendship.dto.LearnerPublicProfileResponse;
import com.edify.api.friendship.dto.SendFriendRequestRequest;
import com.edify.api.security.CurrentUser;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/v1")
@Validated
public class FriendshipController {

    private final LearnerSearchService learnerSearchService;
    private final FriendshipService friendshipService;

    public FriendshipController(LearnerSearchService learnerSearchService, FriendshipService friendshipService) {
        this.learnerSearchService = learnerSearchService;
        this.friendshipService = friendshipService;
    }

    @GetMapping("/users/search")
    public List<LearnerPublicProfileResponse> search(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam @NotBlank String query) {
        return learnerSearchService.search(currentUser.id(), query);
    }

    @PostMapping("/me/friends/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public FriendRequestResponse send(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody SendFriendRequestRequest request) {
        return friendshipService.sendRequest(currentUser.id(), request.receiverId());
    }

    @GetMapping("/me/friends")
    public List<FriendProfileResponse> friends(@AuthenticationPrincipal CurrentUser currentUser) {
        return friendshipService.friends(currentUser.id());
    }

    @GetMapping("/me/friends/requests/received")
    public List<FriendRequestResponse> received(@AuthenticationPrincipal CurrentUser currentUser) {
        return friendshipService.receivedRequests(currentUser.id());
    }

    @GetMapping("/me/friends/requests/sent")
    public List<FriendRequestResponse> sent(@AuthenticationPrincipal CurrentUser currentUser) {
        return friendshipService.sentRequests(currentUser.id());
    }

    @PostMapping("/me/friends/requests/{requestId}/accept")
    public FriendRequestResponse accept(@AuthenticationPrincipal CurrentUser currentUser, @PathVariable Long requestId) {
        return friendshipService.accept(currentUser.id(), requestId);
    }

    @PostMapping("/me/friends/requests/{requestId}/decline")
    public FriendRequestResponse decline(@AuthenticationPrincipal CurrentUser currentUser, @PathVariable Long requestId) {
        return friendshipService.decline(currentUser.id(), requestId);
    }

    @PostMapping("/me/friends/requests/{requestId}/cancel")
    public FriendRequestResponse cancel(@AuthenticationPrincipal CurrentUser currentUser, @PathVariable Long requestId) {
        return friendshipService.cancel(currentUser.id(), requestId);
    }

    @DeleteMapping("/me/friends/{friendUserId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal CurrentUser currentUser, @PathVariable UUID friendUserId) {
        friendshipService.remove(currentUser.id(), friendUserId);
    }
}
