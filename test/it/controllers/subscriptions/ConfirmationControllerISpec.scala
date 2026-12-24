/*
 * Copyright 2026 HM Revenue & Customs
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

package it.controllers.subscriptions

import play.api.test.Helpers.*
import support.ComponentBaseISpec
import uk.gov.hmrc.agentservicesaccount.controllers.routes as homeRoutes
import uk.gov.hmrc.agentservicesaccount.controllers.subscriptions.routes
import stubs.AgentServicesAccountStubs.givenGetAgentRecord
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.CT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.PAYE
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.SA
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT
import uk.gov.hmrc.agentservicesaccount.repository.SessionCacheRepository

class ConfirmationControllerISpec
extends ComponentBaseISpec {

  private val repo = inject[SessionCacheRepository]

  private val agentRegimes = List(
    CT,
    PAYE,
    SA,
    STT
  )

  agentRegimes.foreach(agentRegime => {

    val path = routes.ConfirmationController.showConfirmationPage(agentRegime).url

    s"GET $path" should {

      "return OK and render the confirmation page when user has submitted their complete SubscriptionJourney" in {

        givenAuthorisedAsAgentWith(arn.value, agentRegimes = List(agentRegime))
        givenGetAgentRecord(agentRecord)

        repo.putSession(
          agentRegime.subscriptionJourneyKey,
          subscriptionFullJourney(agentRegime).copy(
            isSubmitted = true,
            agentCodeSaved =
              if (agentRegime == STT)
                Some("XASTT0123456789")
              else
                None
          )
        ).futureValue

        val result = get(path)

        result.status shouldBe OK
        if (agentRegime.subscribesImmediately) {
          val agentCode =
            agentRegime match {
              case STT => "XASTT0123456789"
              case _ => ""
            }
          result.body should include(messages("asa.agent-regime.confirmation-subscribed.title"))
          result.body should include(s"Your agent code is <strong>$agentCode</strong>")
          result.body should include(messages(s"${agentRegime.msgPrefix}.confirmation.p1"))
        }
        else {
          result.body should include(messages("asa.agent-regime.confirmation-submitted.title"))
          result.body should include(messages("asa.agent-regime.confirmation-submitted.panel.body"))
          result.body should include(messages("asa.agent-regime.confirmation-submitted.p1"))
          result.body should include(messages("asa.agent-regime.confirmation-submitted.p2"))
          result.body should include(messages("asa.agent-regime.confirmation-submitted.p3"))
        }
      }

      "redirect to home when user has not submitted their SubscriptionJourney" in {

        givenAuthorisedAsAgentWith(arn.value)
        givenGetAgentRecord(agentRecord)

        repo.putSession(agentRegime.subscriptionJourneyKey, subscriptionBaseJourney).futureValue

        val result = get(path)

        result.status shouldBe SEE_OTHER
        result.header("Location").value should include(homeRoutes.AgentServicesController.root().url)
      }

      "redirect to sign in when user is not authorised" in {

        GivenIsNotLoggedIn()

        val result = get(path)

        result.status shouldBe SEE_OTHER
        result.header("Location").value should include("/bas-gateway/sign-in")
      }

      "redirect when agent is suspended" in {

        givenAuthorisedAsAgentWith(arn.value)

        givenGetAgentRecord(
          agentRecord.copy(
            suspensionDetails = Some(agentRecord.suspensionDetails.get.copy(suspensionStatus = true))
          )
        )

        val result = get(path)

        result.status shouldBe SEE_OTHER

        result.header("Location").value should include("/agent-services-account/account-limited")
      }
    }

  })

}
