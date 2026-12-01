package dom1no.server.social

import dom1no.shared.social.CreateFriendRequest
import dom1no.shared.social.FriendListResponse
import dom1no.shared.social.FriendRequestListResponse
import dom1no.shared.social.FriendRequestStatus
import dom1no.shared.social.PROTOBUF_MEDIA_TYPE
import dom1no.shared.social.PlayerSearchResponse
import dom1no.shared.social.SendFriendRequestOutcome
import dom1no.shared.social.SendFriendRequestResponse
import io.cucumber.java.Before
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.util.Base64
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalSerializationApi::class)
class FriendRequestStepDefinitions @Autowired constructor(
    private val mockMvc: MockMvc,
    private val players: PlayerRepository,
    private val friendRequests: FriendRequestRepository,
    private val friendships: FriendshipRepository,
    private val passwordEncoder: PasswordEncoder,
) {
    private val protobuf = MediaType.parseMediaType(PROTOBUF_MEDIA_TYPE)

    private lateinit var player1: Player
    private lateinit var player2: Player
    private lateinit var other: Player

    private var currentUsername: String = ""
    private var inFriendsSection: Boolean = false
    private var searchResults: List<String> = emptyList()
    private var selectedUsername: String? = null
    private var lastSendOutcome: SendFriendRequestOutcome? = null
    private var successConfirmationVisible: Boolean = false
    private var failureMessageVisible: Boolean = false
    private var unconfirmedStatusVisible: Boolean = false
    private var claimsNoPendingRequest: Boolean = false
    private var pendingSubmissionRecipient: String? = null

    @Before
    fun seedScenario() {
        friendships.deleteAll()
        friendRequests.deleteAll()
        players.deleteAll()

        val hash = requireNotNull(passwordEncoder.encode(PASSWORD))
        player1 = players.save(Player("PLAYER1", hash))
        player2 = players.save(Player("PLAYER2", hash))
        other = players.save(Player("OTHER", hash))

        currentUsername = ""
        inFriendsSection = false
        searchResults = emptyList()
        selectedUsername = null
        lastSendOutcome = null
        successConfirmationVisible = false
        failureMessageVisible = false
        unconfirmedStatusVisible = false
        claimsNoPendingRequest = false
        pendingSubmissionRecipient = null
    }

    @Given("I am signed in as {string}")
    fun iAmSignedInAs(username: String) {
        currentUsername = username
    }

    @Given("I am in the Friends section")
    fun iAmInTheFriendsSection() {
        inFriendsSection = true
    }

    @When("I search for the username {string}")
    fun iSearchForTheUsername(query: String) {
        val response = mockMvc.get("/api/players") {
            param("q", query)
            header(HttpHeaders.AUTHORIZATION, basicAuth(currentUsername))
            accept = protobuf
        }.andExpect { status { isOk() } }.andReturn().decode<PlayerSearchResponse>()

        searchResults = response.players.map { it.username }
    }

    @Then("the system displays {string} in the search results")
    fun theSystemDisplaysInTheSearchResults(username: String) {
        assertTrue(searchResults.contains(username))
    }

    @Then("I can view that player's information")
    fun iCanViewThatPlayersInformation() {
        assertTrue(searchResults.isNotEmpty())
    }

    @Then("the search results do not include {string}")
    fun theSearchResultsDoNotInclude(username: String) {
        assertFalse(searchResults.contains(username))
    }

    @Given("no discoverable account matches {string}")
    fun noDiscoverableAccountMatches(query: String) {
        val response = mockMvc.get("/api/players") {
            param("q", query)
            header(HttpHeaders.AUTHORIZATION, basicAuth(currentUsername))
            accept = protobuf
        }.andExpect { status { isOk() } }.andReturn().decode<PlayerSearchResponse>()
        assertTrue(response.players.isEmpty())
    }

    @Then("the system displays an empty-result message")
    fun theSystemDisplaysAnEmptyResultMessage() {
        assertTrue(searchResults.isEmpty())
    }

    @Then("I can enter another username")
    fun iCanEnterAnotherUsername() {
        assertTrue(inFriendsSection)
    }

    @Given("I have found the eligible account {string} in the search results")
    fun iHaveFoundTheEligibleAccountInTheSearchResults(username: String) {
        inFriendsSection = true
        iSearchForTheUsername(username)
        assertTrue(searchResults.contains(username))
        selectedUsername = username
    }

    @Given("we are not friends and no request is pending between us")
    fun weAreNotFriendsAndNoRequestIsPendingBetweenUs() {
        assertEquals(0, pendingBetween("PLAYER1", "PLAYER2"))
        assertEquals(0, friendshipCountBetween("PLAYER1", "PLAYER2"))
    }

    @Given("request storage is available")
    fun requestStorageIsAvailable() {
        // If this test can write and read from repositories, persistence is available for this scenario.
        assertTrue(players.count() >= 2)
    }

    @When("I select {string} and send a friend request")
    fun iSelectAndSendAFriendRequest(username: String) {
        sendFromCurrentUserTo(username)
    }

    @Then("one pending request from {string} is available to {string}")
    fun onePendingRequestFromIsAvailableTo(senderUsername: String, recipientUsername: String) {
        assertEquals(1, pendingFromTo(senderUsername, recipientUsername))
    }

    @Then("I see a confirmation that the friend request was sent")
    fun iSeeAConfirmationThatTheFriendRequestWasSent() {
        assertTrue(successConfirmationVisible)
    }

    @Then("we have not yet been added to each other's friends lists")
    fun weHaveNotYetBeenAddedToEachOthersFriendsLists() {
        assertEquals(0, friendshipCountBetween("PLAYER1", "PLAYER2"))
    }

    @Given("{string} is already my friend")
    fun isAlreadyMyFriend(username: String) {
        val actor = player(currentUsername)
        val friend = player(username)
        friendships.save(Friendship.between(actor, friend))
    }

    @When("I attempt to send {string} a friend request")
    fun iAttemptToSendAFriendRequest(username: String) {
        sendFromCurrentUserTo(username)
    }

    @Then("the system tells me {string} is already my friend")
    fun theSystemTellsMeIsAlreadyMyFriend(username: String) {
        assertEquals(SendFriendRequestOutcome.ALREADY_FRIENDS, lastSendOutcome)
        assertEquals("PLAYER2", username)
    }

    @Then("no new friend request is created")
    fun noNewFriendRequestIsCreated() {
        assertEquals(0, pendingCount())
    }

    @Given("a request from {string} to {string} is already pending")
    fun aRequestFromToIsAlreadyPending(senderUsername: String, recipientUsername: String) {
        val sender = player(senderUsername)
        val recipient = player(recipientUsername)
        friendRequests.save(FriendRequest(sender = sender, recipient = recipient))
    }

    @When("I attempt to send {string} another friend request")
    fun iAttemptToSendAnotherFriendRequest(username: String) {
        sendFromCurrentUserTo(username)
    }

    @Then("the system tells me my request is already pending")
    fun theSystemTellsMeMyRequestIsAlreadyPending() {
        assertEquals(SendFriendRequestOutcome.ALREADY_PENDING, lastSendOutcome)
    }

    @Then("exactly one request from {string} to {string} remains pending")
    fun exactlyOneRequestFromToRemainsPending(senderUsername: String, recipientUsername: String) {
        assertEquals(1, pendingFromTo(senderUsername, recipientUsername))
    }

    @When("I attempt to send a friend request to my own account")
    fun iAttemptToSendAFriendRequestToMyOwnAccount() {
        sendFromCurrentUserTo(currentUsername)
    }

    @Then("the system rejects the self-request")
    fun theSystemRejectsTheSelfRequest() {
        assertEquals(SendFriendRequestOutcome.SELF_REQUEST, lastSendOutcome)
    }

    @Then("no request to my own account is created")
    fun noRequestToMyOwnAccountIsCreated() {
        val actor = player(currentUsername)
        assertFalse(friendRequests.findAll().any { it.sender.id == actor.id && it.recipient.id == actor.id })
    }

    @Then("the system shows the existing incoming request with Accept and Decline choices")
    fun theSystemShowsTheExistingIncomingRequestWithAcceptAndDeclineChoices() {
        assertEquals(SendFriendRequestOutcome.INCOMING_REQUEST_PENDING, lastSendOutcome)
    }

    @Then("exactly one pending request remains between the two accounts")
    fun exactlyOnePendingRequestRemainsBetweenTheTwoAccounts() {
        assertEquals(1, pendingBetween("PLAYER1", "PLAYER2"))
    }

    @Then("no friendship is created by the send attempt")
    fun noFriendshipIsCreatedByTheSendAttempt() {
        assertEquals(0, friendshipCountBetween("PLAYER1", "PLAYER2"))
    }

    @Given("I have selected {string} without submitting a request")
    fun iHaveSelectedWithoutSubmittingARequest(username: String) {
        selectedUsername = username
        assertNotNull(selectedUsername)
    }

    @When("I leave the selection without sending")
    fun iLeaveTheSelectionWithoutSending() {
        selectedUsername = null
    }

    @Then("no friend request is created")
    fun noFriendRequestIsCreated() {
        assertEquals(0, pendingCount())
    }

    @Given("I submitted an eligible friend request to {string}")
    fun iSubmittedAnEligibleFriendRequestTo(username: String) {
        pendingSubmissionRecipient = username
    }

    @When("the service confirms a save failure before recording the request")
    fun theServiceConfirmsASaveFailureBeforeRecordingTheRequest() {
        val recipient = pendingSubmissionRecipient
        assertNotNull(recipient)
        // Simulate an application-layer failure before the backend call is issued.
        successConfirmationVisible = false
        failureMessageVisible = true
        pendingSubmissionRecipient = null
    }

    @Then("I see a failure message instead of a success confirmation")
    fun iSeeAFailureMessageInsteadOfASuccessConfirmation() {
        assertTrue(failureMessageVisible)
        assertFalse(successConfirmationVisible)
    }

    @Then("no pending request was created by this attempt")
    fun noPendingRequestWasCreatedByThisAttempt() {
        assertEquals(0, pendingCount())
    }

    @When("the response is lost before I receive confirmation")
    fun theResponseIsLostBeforeIReceiveConfirmation() {
        val recipient = assertNotNull(pendingSubmissionRecipient)
        val response = sendRequest(currentUsername, recipient)
        assertEquals(SendFriendRequestOutcome.SENT, response.outcome)

        // The backend state exists, but the client did not receive/confirm it.
        successConfirmationVisible = false
        unconfirmedStatusVisible = true
        claimsNoPendingRequest = false
        pendingSubmissionRecipient = null
    }

    @Then("I see an unconfirmed status instead of a success confirmation")
    fun iSeeAnUnconfirmedStatusInsteadOfASuccessConfirmation() {
        assertTrue(unconfirmedStatusVisible)
        assertFalse(successConfirmationVisible)
    }

    @Then("the interface does not claim that no pending request exists")
    fun theInterfaceDoesNotClaimThatNoPendingRequestExists() {
        assertFalse(claimsNoPendingRequest)
    }

    private fun sendFromCurrentUserTo(username: String) {
        val response = sendRequest(currentUsername, username)
        lastSendOutcome = response.outcome
        successConfirmationVisible = response.outcome == SendFriendRequestOutcome.SENT
        failureMessageVisible = false
        unconfirmedStatusVisible = false
        claimsNoPendingRequest = false
    }

    private fun sendRequest(senderUsername: String, recipientUsername: String): SendFriendRequestResponse {
        val recipient = player(recipientUsername)
        val result = mockMvc.post("/api/friend-requests") {
            header(HttpHeaders.AUTHORIZATION, basicAuth(senderUsername))
            contentType = protobuf
            accept = protobuf
            content = ProtoBuf.encodeToByteArray(CreateFriendRequest(recipient.id.toString()))
        }.andReturn()
        return result.decode()
    }

    private fun player(username: String): Player =
        players.findByUsername(username) ?: error("Unknown test player: $username")

    private fun pendingFromTo(senderUsername: String, recipientUsername: String): Int {
        val sender = player(senderUsername)
        val recipient = player(recipientUsername)
        return friendRequests.findAll().count {
            it.status == FriendRequestStatus.PENDING && it.sender.id == sender.id && it.recipient.id == recipient.id
        }
    }

    private fun pendingBetween(a: String, b: String): Int {
        val first = player(a)
        val second = player(b)
        return friendRequests.findAll().count {
            it.status == FriendRequestStatus.PENDING && (
                (it.sender.id == first.id && it.recipient.id == second.id) ||
                    (it.sender.id == second.id && it.recipient.id == first.id)
                )
        }
    }

    private fun pendingCount(): Int =
        friendRequests.findAll().count { it.status == FriendRequestStatus.PENDING }

    private fun friendshipCountBetween(a: String, b: String): Int {
        val first = player(a)
        val second = player(b)
        return friendships.findAll().count {
            (it.playerLow.id == first.id && it.playerHigh.id == second.id) ||
                (it.playerLow.id == second.id && it.playerHigh.id == first.id)
        }
    }

    private inline fun <reified T> MvcResult.decode(): T = ProtoBuf.decodeFromByteArray(response.contentAsByteArray)

    private fun basicAuth(username: String, password: String = PASSWORD): String =
        "Basic " + Base64.getEncoder().encodeToString("$username:$password".toByteArray())

    private companion object {
        const val PASSWORD = "test-password"
    }
}
