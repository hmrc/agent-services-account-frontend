/*
 * Copyright 2024 HM Revenue & Customs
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
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT

trait AuthStubs {

  def givenAuthorisedAsAgentWith(
    arn: String,
    isAdmin: Boolean = true,
    agentRegimes: List[AgentRegime] = List.empty
  ): StubMapping = {
    val credRole =
      if (isAdmin)
        "Admin"
      else
        "Assistant"
    val agentEnrolment =
      s"""
         |{
         |    "key": "HMRC-AS-AGENT",
         |    "identifiers": [{ "key": "AgentReferenceNumber", "value": "$arn" }]
         |  }
         |""".stripMargin
    val sttEnrolment =
      s"""
         |{
         |    "key": "HMRC-STT-AGENT",
         |    "identifiers": [{ "key": "STTID", "value": "XASTT0123456789" }]
         |  }
         |""".stripMargin
    val enrolments = List(
      Some(agentEnrolment),
      if (agentRegimes.contains(STT))
        Some(sttEnrolment)
      else
        None
    ).flatten.mkString(",")
    stubFor(post(urlEqualTo("/auth/authorise"))
      .willReturn(
        aResponse()
          .withStatus(200).withBody(
            s"""{
               |  "internalId": "some-id",
               |  "affinityGroup": "Agent",
               |  "credentialRole": "$credRole",
               |  "agentInformation": {
               |    "agentCode": "ABC123"
               |  },
               |  "groupIdentifier": "testGroupId",
               |  "allEnrolments": [$enrolments]
               |
               |}""".stripMargin
          )
      ))
  }

  def givenAuthorisedAsAgentWithInactiveCt(
    arn: String,
    isAdmin: Boolean = true
  ): StubMapping = {
    val credRole =
      if (isAdmin)
        "Admin"
      else
        "Assistant"
    stubFor(post(urlEqualTo("/auth/authorise"))
      .willReturn(
        aResponse()
          .withStatus(200).withBody(
            s"""{
               |  "internalId": "some-id",
               |  "affinityGroup": "Agent",
               |  "credentialRole": "$credRole",
               |  "agentInformation": {
               |    "agentCode": "ABC123"
               |  },
               |  "groupIdentifier": "testGroupId",
               |  "allEnrolments": [
               |    {
               |      "key": "HMRC-AS-AGENT",
               |      "identifiers": [
               |        {
               |          "key": "AgentReferenceNumber",
               |          "value": "$arn"
               |        }
               |      ]
               |    },
               |    {
               |      "key": "IR-CT-AGENT",
               |      "state": "Inactive",
               |      "identifiers": [
               |        {
               |          "key": "IRAgentReference",
               |          "value": "C123456"
               |        }
               |      ]
               |    }
               |  ]
               |}""".stripMargin
          )
      ))
  }

  def givenFullAuthorisedAsAgentWith(
    arn: String,
    providerId: String,
    isAdmin: Boolean = false,
    email: String = "bob@builder.com"
  ): StubMapping = {
    val credRole =
      if (isAdmin)
        "Admin"
      else
        "Assistant"
    stubFor(post(urlEqualTo("/auth/authorise"))
      .willReturn(
        aResponse()
          .withStatus(200).withBody(
            s"""{
               |  "internalId": "some-id",
               |  "affinityGroup": "Agent",
               |  "credentialRole": "$credRole",
               |  "email": "$email",
               |  "agentInformation": {
               |    "agentCode": "ABC123"
               |  },
               |  "groupIdentifier": "testGroupId",
               |  "optionalCredentials": {
               |    "providerId": "$providerId",
               |    "providerType": "whatever"
               |  },
               |  "optionalName": {
               |    "name": "Bob",
               |    "lastName": "The Builder"
               |  },
               |  "allEnrolments": [{
               |    "key": "HMRC-AS-AGENT",
               |    "identifiers": [{ "key": "AgentReferenceNumber", "value": "$arn" }]
               |  }]
               |
               |}""".stripMargin
          )
      ))
  }

  def GivenIsNotLoggedIn(): StubMapping =
    stubFor(post(urlPathEqualTo(s"/auth/authorise"))
      .willReturn(aResponse()
        .withHeader("WWW-Authenticate", """MDTP detail="BearerTokenExpired"""")
        .withStatus(401)))

  def givenAuthorisedWithStride(): StubMapping =
    stubFor(post(urlEqualTo("/auth/authorise"))
      .willReturn(
        aResponse()
          .withStatus(200)
          .withHeader("Content-Type", "application/json")
          .withBody(
            // language=JSON
            s"""
               |{
               |  "authorise": [
               |    { "authProviders": ["PrivilegedApplication"] }
               |  ]
               |}
           """.stripMargin
          )
      ))

}
