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

package stubs

import com.github.tomakehurst.wiremock.client.WireMock.*
import com.github.tomakehurst.wiremock.stubbing.StubMapping
import play.api.http.Status.OK
import play.api.libs.json.Json
import uk.gov.hmrc.agentservicesaccount.models.AgentDetailsDesResponse
import uk.gov.hmrc.agentservicesaccount.models.AgentRecordUpdateResponse
import uk.gov.hmrc.agentservicesaccount.models.Arn
import uk.gov.hmrc.agentservicesaccount.models.PendingChangeRequest
import uk.gov.hmrc.agentservicesaccount.models.PendingChangeRequest.connectorWrites
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.*
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionInfo
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionStatus.*

object AgentServicesAccountStubs {

  def stubASAGetResponse(model: PendingChangeRequest): StubMapping = stubFor(
    get(urlEqualTo(s"/agent-services-account/change-of-details-request/${model.arn.value}"))
      .willReturn(
        aResponse()
          .withStatus(OK)
          .withBody(Json.toJson(model)(connectorWrites).toString())
      )
  )

  def stubASAGetResponseError(
    arn: Arn,
    status: Int
  ): StubMapping = stubFor(get(urlEqualTo(s"/agent-services-account/change-of-details-request/${arn.value}"))
    .willReturn(
      aResponse().withStatus(status)
    ))

  def stubASAPostResponse(status: Int): StubMapping = stubFor(post(urlEqualTo(s"/agent-services-account/change-of-details-request"))
    .willReturn(
      aResponse().withStatus(status)
    ))

  def stubASADeleteResponse(
    arn: Arn,
    status: Int
  ): StubMapping = stubFor(delete(urlEqualTo(s"/agent-services-account/change-of-details-request/${arn.value}"))
    .willReturn(
      aResponse().withStatus(status)
    ))

  def givenSubscriptionInfoResponse(subscriptionInfo: Seq[SubscriptionInfo] = Seq(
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
  )): StubMapping = {
    stubFor(get(urlPathEqualTo(s"/agent-services-account/subscription-info"))
      .willReturn(
        aResponse()
          .withStatus(OK)
          .withBody(Json.toJson(subscriptionInfo).toString())
      ))
  }

  def givenStartSubscriptionResponse(
    agentRegime: AgentRegime,
    status: Int
  ): StubMapping = {
    val responseBody =
      if (status == OK && agentRegime == STT)
        Json.obj("agentCode" -> "XASTT0123456789").toString()
      else
        ""

    stubFor(post(urlEqualTo(s"/agent-services-account/subscription-request/$agentRegime"))
      .willReturn(
        aResponse()
          .withStatus(status)
          .withBody(responseBody)
      ))
  }

  def givenGetAgentRecord(agentRecord: AgentDetailsDesResponse): StubMapping = stubFor(
    get(urlEqualTo("/agent-services-account/agent-record-with-checks"))
      .willReturn(
        aResponse()
          .withStatus(OK)
          .withBody(Json.toJson(agentRecord).toString)
      )
  )

  def givenGetAgentRecordErrorResponse(status: Int): StubMapping = stubFor(
    get(urlEqualTo("/agent-services-account/agent-record-with-checks"))
      .willReturn(
        aResponse()
          .withStatus(status)
      )
  )

  def stubAgentRecordUpdateResponseSuccess(agentRecordUpdateResponse: AgentRecordUpdateResponse): StubMapping = stubFor(
    put(urlEqualTo(s"/agent-services-account/agent-record-update"))
      .willReturn(
        aResponse()
          .withStatus(OK)
          .withBody(Json.toJson(agentRecordUpdateResponse).toString)
      )
  )

  def stubAgentRecordUpdateResponse(status: Int): StubMapping = stubFor(put(urlEqualTo(s"/agent-services-account/agent-record-update"))
    .willReturn(
      aResponse().withStatus(status)
    ))

}
