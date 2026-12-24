/*
 * Copyright 2022 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package it.connectors

import play.api.http.Status.FORBIDDEN
import play.api.http.Status.INTERNAL_SERVER_ERROR
import play.api.http.Status.NOT_FOUND
import play.api.http.Status.NO_CONTENT
import play.api.http.Status.OK
import play.api.test.Helpers.await
import play.api.test.Helpers.defaultAwaitTimeout
import play.api.test.Injecting
import support.BaseISpec
import uk.gov.hmrc.agentservicesaccount.connectors.AgentServicesAccountConnector
import uk.gov.hmrc.agentservicesaccount.models.AgentRecordUpdateRequest
import uk.gov.hmrc.agentservicesaccount.models.AgentRecordUpdateResponse
import uk.gov.hmrc.agentservicesaccount.models.Arn
import uk.gov.hmrc.agentservicesaccount.models.PendingChangeRequest
import stubs.AgentServicesAccountStubs.*
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.CT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.PAYE
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.SA
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.CtSubscriptionRequest
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.PayeSubscriptionRequest
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SaSubscriptionRequest
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SttSubscriptionRequest
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionInfo
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionRequest
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionStatus.*
import uk.gov.hmrc.agentservicesaccount.utils.RequestSupport.hc
import uk.gov.hmrc.http.UpstreamErrorResponse

import java.time.Instant
import java.time.temporal.ChronoUnit

class AgentServicesAccountConnectorISpec
extends BaseISpec
with Injecting {

  val exampleArn: Arn = Arn("XARN1234567")
  val exampleModel: PendingChangeRequest = PendingChangeRequest(exampleArn, Instant.now().truncatedTo(ChronoUnit.SECONDS))
  val connector: AgentServicesAccountConnector = inject[AgentServicesAccountConnector]

  ".findChangeRequest" should {

    "return a PendingChangeRequest model when one is returned by agent-services-account" in {
      stubASAGetResponse(exampleModel)

      val result = connector.findChangeRequest(exampleArn)
      await(result) shouldBe Some(exampleModel)
    }

    "return None when no details could be found" in {
      stubASAGetResponseError(exampleArn, NOT_FOUND)

      val result = connector.findChangeRequest(exampleArn)
      await(result) shouldBe None
    }

    "return None when an unexpected status is returned" in {
      stubASAGetResponseError(exampleArn, FORBIDDEN)

      val result = connector.findChangeRequest(exampleArn)
      await(result) shouldBe None
    }
  }

  ".insertChangeRequest" should {

    "return nothing when a NO_CONTENT (204) response is returned by agent-services-account" in {
      stubASAPostResponse(NO_CONTENT)

      val result = connector.insertChangeRequest(exampleModel)
      await(result) shouldBe ()
    }

    "throw an UpstreamErrorResponse exception when an unexpected status is returned by agent-services-account" in {
      stubASAPostResponse(FORBIDDEN)

      intercept[UpstreamErrorResponse](await(connector.insertChangeRequest(exampleModel)))
    }
  }

  ".deleteChangeRequest" should {

    "return true when a NO_CONTENT (204) response is returned by agent-services-account" in {
      stubASADeleteResponse(exampleArn, NO_CONTENT)

      val result = connector.deleteChangeRequest(exampleArn)
      await(result) shouldBe true
    }

    "return false when a NOT_FOUND (404) response is returned by agent-services-account" in {
      stubASADeleteResponse(exampleArn, NOT_FOUND)

      val result = connector.deleteChangeRequest(exampleArn)
      await(result) shouldBe false
    }

    "return false when an unexpected status is returned by agent-services-account" in {
      stubASADeleteResponse(exampleArn, FORBIDDEN)

      val result = connector.deleteChangeRequest(exampleArn)
      await(result) shouldBe false
    }
  }

  ".getSubscriptionInfo" should {

    "return a sequence of SubscriptionInfo models when returned by agent-services-account" in {
      givenSubscriptionInfoResponse()

      val result = connector.getSubscriptionInfo(Seq(PAYE, CT, SA))

      await(result) shouldBe Seq(
        SubscriptionInfo(
          regime = PAYE,
          subscriptionStatus = SubscriptionInProgress
        ),
        SubscriptionInfo(
          regime = CT,
          subscriptionStatus = SubscriptionInProgress
        ),
        SubscriptionInfo(
          regime = SA,
          subscriptionStatus = SubscriptionInProgress
        ),
        SubscriptionInfo(
          regime = STT,
          subscriptionStatus = Subscribed
        )
      )
    }

  }

  ".getAgentRecord" should {
    "return the agent record for a given agent" in {
      givenGetAgentRecord(agentRecord)

      await(connector.getAgentRecord) shouldBe agentRecord
    }

    "throw exception when 204 response" in {
      givenGetAgentRecordErrorResponse(204)
      intercept[UpstreamErrorResponse] {
        await(connector.getAgentRecord)
      }
    }
  }

  ".updateAgentRecord" should {
    val agentRecordUpdateRequest: AgentRecordUpdateRequest = AgentRecordUpdateRequest(
      agencyDetails = Some(agencyDetails)
    )

    "return nothing when a OK (200) response is returned by agent-services-account" in {
      val response = AgentRecordUpdateResponse(processingDate = Instant.now())
      stubAgentRecordUpdateResponseSuccess(response)

      val result = connector.updateAgentRecord(agentRecordUpdateRequest)
      await(result) shouldBe response
    }

    "throw an UpstreamErrorResponse exception when an unexpected status is returned by agent-services-account" in {
      stubAgentRecordUpdateResponse(FORBIDDEN)

      intercept[UpstreamErrorResponse](await(connector.updateAgentRecord(agentRecordUpdateRequest)))
    }
  }

  ".submitSubscriptionRequest" should {
    val exampleAgentName = "Example Agent Ltd"
    val exampleContactName = "Jane Agent"
    val examplePhoneNumber = "01632 960 001"
    val exampleEmailAddress = "jane.agent@example.com"
    val exampleSubscriptionAddress = uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionAddress(
      line1 = "1 High Street",
      line2 = "Village",
      line3 = Some("County"),
      line4 = None,
      postCode = Some("AA1 1AA")
    )

    val exampleCtRequest = CtSubscriptionRequest(
      agentName = exampleAgentName,
      contactName = exampleContactName,
      phoneNumber = Some(examplePhoneNumber),
      emailAddress = Some(exampleEmailAddress),
      address = exampleSubscriptionAddress,
      countryCode = "GB",
      isWelsh = false
    )

    val exampleSaRequest = SaSubscriptionRequest(
      agentName = exampleAgentName,
      contactName = exampleContactName,
      phoneNumber = Some(examplePhoneNumber),
      emailAddress = Some(exampleEmailAddress),
      address = exampleSubscriptionAddress,
      countryCode = "GB",
      isWelsh = false
    )

    val examplePayeRequest = PayeSubscriptionRequest(
      agentName = exampleAgentName,
      contactName = exampleContactName,
      phoneNumber = Some(examplePhoneNumber),
      emailAddress = Some(exampleEmailAddress),
      address = exampleSubscriptionAddress,
      isWelsh = false
    )

    val exampleSttRequest = SttSubscriptionRequest(
      agentName = exampleAgentName,
      contactName = exampleContactName,
      phoneNumber = Some(examplePhoneNumber),
      emailAddress = Some(exampleEmailAddress),
      address = exampleSubscriptionAddress,
      isWelsh = false
    )

    val getSubscriptionRequestForAgentRegime: Map[AgentRegime, SubscriptionRequest] = Map(
      (CT, exampleCtRequest),
      (PAYE, examplePayeRequest),
      (SA, exampleSaRequest),
      (STT, exampleSttRequest)
    )

    List(
      CT,
      PAYE,
      SA,
      STT
    ).foreach(agentRegime => {
      s"return nothing when a OK (200) response is returned by agent-services-account for $agentRegime" in {
        givenStartSubscriptionResponse(agentRegime, OK)

        val request = getSubscriptionRequestForAgentRegime(agentRegime)
        val result = connector.submitSubscriptionRequest(request, agentRegime)
        await(result) shouldBe (
          if (agentRegime == STT)
            Some("XASTT0123456789")
          else
            None
        )
      }

      s"throw an UpstreamErrorResponse exception when an unexpected status is returned by agent-services-account for $agentRegime" in {
        givenStartSubscriptionResponse(agentRegime, INTERNAL_SERVER_ERROR)

        val request = getSubscriptionRequestForAgentRegime(agentRegime)
        intercept[UpstreamErrorResponse](await(connector.submitSubscriptionRequest(request, agentRegime)))
      }
    })
  }

}
