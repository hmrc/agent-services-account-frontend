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

package support

import uk.gov.hmrc.agentservicesaccount.models.Arn
import uk.gov.hmrc.agentservicesaccount.models.SuspensionDetails
import uk.gov.hmrc.agentservicesaccount.models.Utr
import uk.gov.hmrc.agentservicesaccount.models.desiDetails.CtChanges
import uk.gov.hmrc.agentservicesaccount.models.desiDetails.DesignatoryDetails
import uk.gov.hmrc.agentservicesaccount.models.desiDetails.OtherServices
import uk.gov.hmrc.agentservicesaccount.models.desiDetails.SaChanges
import uk.gov.hmrc.agentservicesaccount.models.AgencyDetails
import uk.gov.hmrc.agentservicesaccount.models.AgentDetailsDesResponse
import uk.gov.hmrc.agentservicesaccount.models.BusinessAddress
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.CT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.PAYE
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.SA
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionJourney
import uk.gov.hmrc.auth.core.retrieve.AgentInformation
import uk.gov.hmrc.auth.core.retrieve.Credentials
import uk.gov.hmrc.auth.core.retrieve.Email
import uk.gov.hmrc.auth.core.retrieve.Name
import uk.gov.hmrc.auth.core.retrieve.~
import uk.gov.hmrc.auth.core.Enrolment
import uk.gov.hmrc.auth.core.EnrolmentIdentifier
import uk.gov.hmrc.auth.core.Enrolments
import uk.gov.hmrc.auth.core.User

import scala.concurrent.Future

trait TestConstants {

  val arn: Arn = Arn("TARN0000001")
  val credentialRole: User.type = User
  val agentEnrolment: Set[Enrolment] = Set(
    Enrolment(
      "HMRC-AS-AGENT",
      Seq(EnrolmentIdentifier("AgentReferenceNumber", arn.value)),
      state = "Active",
      delegatedAuthRule = None
    )
  )
  val testAgentInformation = AgentInformation(
    agentId = None,
    agentCode = Some("ABC123"),
    agentFriendlyName = None
  )

  val ggCredentials: Credentials = Credentials("ggId", "GovernmentGateway")

  val authResponse: Future[Enrolments ~ Some[Credentials] ~ Some[Email] ~ Some[Name] ~ Some[User.type]] = Future.successful(
    new ~(
      new ~(
        new ~(
          new ~(
            Enrolments(agentEnrolment),
            Some(ggCredentials)
          ),
          Some(Email("test@email.com"))
        ),
        Some(Name(Some("Troy"), Some("Barnes")))
      ),
      Some(credentialRole)
    )
  )

  val suspensionDetailsResponse: Future[SuspensionDetails] = Future.successful(SuspensionDetails(suspensionStatus = false, None))

  val agencyDetails: AgencyDetails = AgencyDetails(
    agencyName = Some("My Agency"),
    agencyEmail = Some("abc@abc.com"),
    agencyTelephone = Some("07345678901"),
    agencyAddress = Some(BusinessAddress(
      "25 Any Street",
      Some("Central Grange"),
      Some("Telford"),
      None,
      Some("TF4 3TR"),
      "GB"
    ))
  )

  val emptyAgencyDetails: AgencyDetails = AgencyDetails(
    None,
    None,
    None,
    None
  )

  val emptyAgencyDetailsDesResponse: AgentDetailsDesResponse = AgentDetailsDesResponse(
    uniqueTaxReference = Some(Utr("1234567890")),
    agencyDetails = None,
    suspensionDetails = None
  )

  val emptyOtherServices: OtherServices = OtherServices(
    saChanges = SaChanges(
      applyChanges = false,
      saAgentReference = None
    ),
    ctChanges = CtChanges(
      applyChanges = false,
      ctAgentReference = None
    )
  )

  val desiDetailsWithEmptyOtherServices: DesignatoryDetails = DesignatoryDetails(agencyDetails, emptyOtherServices)

  val agentDetails: AgencyDetails = AgencyDetails(
    Some("My Agency"),
    Some("abc@abc.com"),
    Some("07345678901"),
    Some(BusinessAddress(
      "25 Any Street",
      Some("Central Grange"),
      Some("Telford"),
      None,
      Some("TF4 3TR"),
      "GB"
    ))
  )

  val suspensionDetails: SuspensionDetails = SuspensionDetails(suspensionStatus = false, None)

  val agentRecord: AgentDetailsDesResponse = AgentDetailsDesResponse(
    uniqueTaxReference = Some(Utr("0123456789")),
    agencyDetails = Some(agentDetails),
    suspensionDetails = Some(suspensionDetails)
  )

  val ctChangesOtherServices = OtherServices(
    saChanges = SaChanges(
      applyChanges = false,
      saAgentReference = None
    ),
    ctChanges = CtChanges(
      applyChanges = true,
      ctAgentReference = None
    )
  )

  val saChangesOtherServices = OtherServices(
    saChanges = SaChanges(
      applyChanges = true,
      saAgentReference = None
    ),
    ctChanges = CtChanges(
      applyChanges = false,
      ctAgentReference = None
    )
  )

  val desiDetailsCtChangesOtherServices = DesignatoryDetails(agencyDetails, ctChangesOtherServices)
  val desiDetailsSaChangesOtherServices = DesignatoryDetails(agencyDetails, saChangesOtherServices)

  val subscriptionAgencyDetails: AgencyDetails = AgencyDetails(
    agencyName = Some("Agency Name"),
    agencyEmail = Some("joe@bloggs.com"),
    agencyTelephone = Some("01237654321"),
    agencyAddress = Some(BusinessAddress(
      "25 Any Street",
      Some("Central Grange"),
      Some("Telford"),
      None,
      Some("TF4 3TR"),
      "GB"
    ))
  )

  case class RegimeWithRedirectLocation(
    agentRegime: AgentRegime,
    redirectLocation: String
  )

  val subscriptionBaseJourney: SubscriptionJourney = SubscriptionJourney(
    asaDetails = subscriptionAgencyDetails
  )

  val ctSaSubscriptionFullJourney: SubscriptionJourney = SubscriptionJourney(
    asaDetails = subscriptionAgencyDetails,
    useCustomBusinessName = Some(false),
    businessNameAnswer = None,
    useCustomPhoneNumber = Some(false),
    phoneNumberAnswer = None,
    useCustomEmail = Some(false),
    emailAnswer = None,
    useCustomAddress = Some(false),
    addressAnswer = None
  )

  val ctSaSubscriptionFullCustomJourney: SubscriptionJourney = SubscriptionJourney(
    asaDetails = subscriptionAgencyDetails,
    useCustomBusinessName = Some(true),
    businessNameAnswer = Some("Custom Name"),
    useCustomPhoneNumber = Some(true),
    phoneNumberAnswer = Some("123456"),
    useCustomEmail = Some(true),
    emailAnswer = Some("custom@test.com"),
    useCustomAddress = Some(true),
    addressAnswer = Some(BusinessAddress(
      addressLine1 = "Line 1",
      addressLine2 = Some("Line 2"),
      addressLine3 = Some("Line 3"),
      addressLine4 = Some("Line 4"),
      postalCode = Some("AA1 1AA"),
      countryCode = "GB"
    ))
  )

  val payeSttSubscriptionFullJourney: SubscriptionJourney = ctSaSubscriptionFullJourney.copy(
    useCustomBusinessName = None,
    businessNameAnswer = None,
    contactName = Some("My Name")
  )

  val payeSttSubscriptionFullCustomJourney: SubscriptionJourney = ctSaSubscriptionFullCustomJourney.copy(
    useCustomBusinessName = None,
    businessNameAnswer = None,
    contactName = Some("My Name")
  )

  def subscriptionFullJourney(
    agentRegime: AgentRegime,
    customAnswers: Boolean = false
  ): SubscriptionJourney =
    (agentRegime, customAnswers) match {
      case (CT | SA, false) => ctSaSubscriptionFullJourney
      case (PAYE | STT, false) => payeSttSubscriptionFullJourney
      case (CT | SA, true) => ctSaSubscriptionFullCustomJourney
      case (PAYE | STT, true) => payeSttSubscriptionFullCustomJourney
    }

  def completeString(
    journey: SubscriptionJourney,
    agentRegime: AgentRegime
  ): String =
    if (journey.isComplete(agentRegime))
      "complete"
    else
      "not complete"

}
