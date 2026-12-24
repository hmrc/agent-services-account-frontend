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

import com.google.inject.AbstractModule
import org.scalamock.scalatest.MockFactory
import org.scalatest.concurrent.IntegrationPatience
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.matchers.should.Matchers
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.Application
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import play.api.libs.json.OWrites
import play.api.mvc.*
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import stubs.AgentServicesAccountStubs.*
import support.BaseISpec
import support.UnitSpec
import uk.gov.hmrc.agentservicesaccount.connectors.AgentServicesAccountConnector
import uk.gov.hmrc.agentservicesaccount.controllers.subscriptions.CheckYourAnswersController
import uk.gov.hmrc.agentservicesaccount.models.*
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.CT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.PAYE
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.SA
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionJourney
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionRequest
import uk.gov.hmrc.agentservicesaccount.services.SessionCacheService
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.authorise.Predicate
import uk.gov.hmrc.auth.core.retrieve.Retrieval
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.http.client.HttpClientV2

import scala.concurrent.ExecutionContext
import scala.concurrent.Future

class CheckYourAnswersControllerISpec
extends BaseISpec
with UnitSpec
with Matchers
with GuiceOneAppPerSuite
with ScalaFutures
with IntegrationPatience
with MockFactory {

  private val agentRegimes = List(
    CT,
    PAYE,
    SA,
    STT
  )

  class TestSetup(agentRegime: AgentRegime) {

    private val testArn = "TARN0000001"

    private val stubAuthConnector =
      new AuthConnector {
        private val authJson = Json.obj(
          "agentInformation" -> Json.obj(
            "agentCode" -> "ABC123"
          ),
          "groupIdentifier" -> "testGroupId",
          "allEnrolments" -> Json.arr(
            Json.obj(
              "key" -> "HMRC-AS-AGENT",
              "identifiers" -> Json.arr(
                Json.obj("key" -> "AgentReferenceNumber", "value" -> testArn)
              )
            )
          ),
          "affinityGroup" -> "Agent"
        )

        override def authorise[A](
          predicate: Predicate,
          retrieval: Retrieval[A]
        )(
          implicit
          hc: HeaderCarrier,
          ec: ExecutionContext
        ): Future[A] = Future.successful(retrieval.reads.reads(authJson).get)
      }

    implicit val ec: ExecutionContext = ExecutionContext.global

    val agentServicesAccountConnector: AgentServicesAccountConnector =
      new AgentServicesAccountConnector(
        http = stub[HttpClientV2],
        appConfig = appConfig
      ) {
        override def getAgentRecord(implicit rh: RequestHeader): Future[AgentDetailsDesResponse] = Future.successful(
          AgentDetailsDesResponse(
            uniqueTaxReference = Some(Utr("0123456789")),
            agencyDetails = Some(subscriptionAgencyDetails),
            suspensionDetails = Some(SuspensionDetails(suspensionStatus = false, None))
          )
        )

        override def submitSubscriptionRequest(
          subscriptionRequest: SubscriptionRequest,
          agentRegime: AgentRegime
        )(implicit hc: HeaderCarrier): Future[Option[String]] =
          Future.successful(
            if (agentRegime == STT)
              Some("XASTT0123456789")
            else
              None
          )
      }

    val overrides: AbstractModule =
      new AbstractModule {
        override def configure(): Unit = {
          bind(classOf[AuthConnector]).toInstance(stubAuthConnector)
          bind(classOf[AgentServicesAccountConnector]).toInstance(agentServicesAccountConnector)
        }
      }

    implicit lazy val app: Application = new GuiceApplicationBuilder()
      .configure(
        "auditing.enabled" -> false,
        "metrics.enabled" -> false
      )
      .overrides(overrides)
      .build()

    val controller: CheckYourAnswersController = app.injector.instanceOf[CheckYourAnswersController]

    val sessionCache: SessionCacheService = app.injector.instanceOf[SessionCacheService]

    val session: Map[String, String] = Map("sessionId" -> "test-session")

    def fakeRequest: FakeRequest[AnyContentAsEmpty.type] = FakeRequest().withSession(session.toSeq*)

    def cacheJourney(journey: SubscriptionJourney): Unit = {
      implicit val request: FakeRequest[AnyContentAsEmpty.type] = fakeRequest
      implicit val writes: OWrites[SubscriptionJourney] = Json.writes[SubscriptionJourney]

      sessionCache.put(agentRegime.subscriptionJourneyKey, journey).futureValue
    }

  }

  agentRegimes.foreach(agentRegime => {

    s"GET /subscription/$agentRegime/check-your-answers" should {

      "return OK and render page when valid data present" in new TestSetup(agentRegime) {
        cacheJourney(subscriptionFullJourney(agentRegime))

        val result = controller.showPage(agentRegime)(fakeRequest).futureValue

        status(result) shouldBe OK

        val content = contentAsString(result)
        content should include(messages(s"${agentRegime.msgPrefix}.check-your-answers.h1"))
        if (List(PAYE, STT).contains(agentRegime)) {
          content should include(messages(s"${agentRegime.msgPrefix}.check-your-answers.contact-name"))
          content should include("My Name")
          content should not include (messages(s"${agentRegime.msgPrefix}.check-your-answers.business-name"))
          content should not include ("Agency name")
        }
        else {
          content should include(messages(s"${agentRegime.msgPrefix}.check-your-answers.business-name"))
          content should include("Agency Name")
          content should not include (messages(s"${agentRegime.msgPrefix}.check-your-answers.contact-name"))
          content should not include ("My Name")
        }
        content should include(messages(s"${agentRegime.msgPrefix}.check-your-answers.phone-number"))
        content should include("01237654321")
        content should include(messages(s"${agentRegime.msgPrefix}.check-your-answers.email"))
        content should include("joe@bloggs.com")
        content should include(messages(s"${agentRegime.msgPrefix}.check-your-answers.address"))
        content should include("25 Any Street")
        content should include(messages(s"${agentRegime.msgPrefix}.check-your-answers.submit-button"))
      }

      "redirect to homepage when journey data missing" in new TestSetup(agentRegime) {
        val invalidJourney = SubscriptionJourney(
          asaDetails = AgencyDetails(
            agencyName = None,
            agencyEmail = None,
            agencyTelephone = None,
            agencyAddress = None
          ),
          doYouAlreadyManage = Some(false),
          useCustomBusinessName = Some(true),
          businessNameAnswer = None,
          useCustomPhoneNumber = Some(true),
          phoneNumberAnswer = None,
          useCustomEmail = Some(true),
          emailAnswer = None,
          useCustomAddress = Some(true),
          addressAnswer = None
        )

        cacheJourney(invalidJourney)

        val result = controller.showPage(agentRegime)(fakeRequest).futureValue

        status(result) shouldBe SEE_OTHER
        redirectLocation(result).value shouldBe "/agent-services-account/home"
      }
      "redirect to confirmation page when journey complete" in new TestSetup(agentRegime) {
        cacheJourney(subscriptionFullJourney(agentRegime).copy(isSubmitted = true))

        val result = controller.showPage(agentRegime)(fakeRequest).futureValue

        status(result) shouldBe SEE_OTHER
        redirectLocation(result).value shouldBe s"/agent-services-account/subscription/$agentRegime/confirmation"
      }
    }

    s"POST /subscription/$agentRegime/check-your-answers" should {

      "redirect when submission succeeds" in new TestSetup(agentRegime) {
        private val request = FakeRequest(POST, "/")
          .withSession(session.toSeq*)
          .withFormUrlEncodedBody()

        cacheJourney(subscriptionFullJourney(agentRegime))
        givenStartSubscriptionResponse(agentRegime, OK)

        implicit val implicitRequest: FakeRequest[AnyContentAsFormUrlEncoded] = request

        val result = controller.onSubmit(agentRegime)(fakeRequest).futureValue

        status(result) shouldBe SEE_OTHER
        redirectLocation(result).value should include(s"/agent-services-account/subscription/$agentRegime/confirmation")
        val updated: Option[SubscriptionJourney] = sessionCache.get[SubscriptionJourney](agentRegime.subscriptionJourneyKey).futureValue
        updated shouldBe defined
        updated.value.isSubmitted shouldBe true
        if (agentRegime == STT)
          updated.value.agentCodeSaved shouldBe Some("XASTT0123456789")
        else
          updated.value.agentCodeSaved shouldBe None
      }

      "redirect to homepage when journey data missing" in new TestSetup(agentRegime) {
        cacheJourney(subscriptionBaseJourney)

        val result = controller.onSubmit(agentRegime)(fakeRequest).futureValue

        status(result) shouldBe SEE_OTHER
        redirectLocation(result).value shouldBe "/agent-services-account/home"
      }

      "redirect to confirmation page when journey complete" in new TestSetup(agentRegime) {
        cacheJourney(subscriptionFullJourney(agentRegime).copy(isSubmitted = true))

        val result = controller.onSubmit(agentRegime)(fakeRequest).futureValue

        status(result) shouldBe SEE_OTHER
        redirectLocation(result).value shouldBe s"/agent-services-account/subscription/$agentRegime/confirmation"
      }
    }

  })

}
