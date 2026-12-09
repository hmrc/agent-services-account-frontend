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

package uk.gov.hmrc.agentservicesaccount.models.subscriptions

import uk.gov.hmrc.agentservicesaccount.models.BusinessAddress
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.CT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.PAYE
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.SA
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT
import uk.gov.hmrc.agentservicesaccount.utils.PostcodeNormaliser

case class SubscriptionCyaData(
  name: String,
  phoneNumber: String,
  email: String,
  address: BusinessAddress
) {

  private val subscriptionRequestPhoneNumber = phoneNumber.replaceAll("[^0-9]", "")

  private def toSubscriptionAddress(
    address: BusinessAddress,
    countryName: Option[String] = None
  ): SubscriptionAddress = {
    val line4: Option[String] =
      (address.countryCode == "GB", countryName.isDefined) match {
        case (false, true) => countryName
        case _ => address.addressLine4
      }
    val asaDetailsAgencyAddress = SubscriptionAddress(
      line1 = address.addressLine1,
      line2 = address.addressLine2.getOrElse(""),
      line3 = address.addressLine3,
      line4 = line4,
      postCode = address.postalCode.map(PostcodeNormaliser.normalise)
    )
    asaDetailsAgencyAddress
  }

  private def toSttSubscriptionAddress(address: BusinessAddress): SubscriptionAddress = {
    val asaDetailsAgencyAddress = SubscriptionAddress(
      line1 = address.addressLine1,
      line2 = address.addressLine2.getOrElse(""),
      line3 = address.combinedLine3And4,
      line4 = None,
      postCode = address.postalCode.map(PostcodeNormaliser.normalise)
    )
    asaDetailsAgencyAddress
  }

  private def toCtSubscriptionRequest(
    countryName: String,
    isWelsh: Boolean
  ): CtSubscriptionRequest = {
    CtSubscriptionRequest(
      agentName = name,
      contactName = name,
      phoneNumber = Some(subscriptionRequestPhoneNumber),
      emailAddress = Some(email),
      address = toSubscriptionAddress(address, Some(countryName)),
      countryCode = address.countryCode,
      isWelsh = isWelsh
    )
  }

  private def toSaSubscriptionRequest(
    countryName: String,
    isWelsh: Boolean
  ): SaSubscriptionRequest = {
    SaSubscriptionRequest(
      agentName = name,
      contactName = name,
      phoneNumber = Some(subscriptionRequestPhoneNumber),
      emailAddress = Some(email),
      address = toSubscriptionAddress(address, Some(countryName)),
      countryCode = address.countryCode,
      isWelsh = isWelsh
    )
  }

  private def toPayeSubscriptionRequest(
    asaAgentName: String,
    isWelsh: Boolean
  ): PayeSubscriptionRequest = {
    PayeSubscriptionRequest(
      agentName = asaAgentName,
      contactName = name,
      phoneNumber = Some(subscriptionRequestPhoneNumber),
      emailAddress = Some(email),
      address = toSubscriptionAddress(address),
      isWelsh = isWelsh
    )
  }

  private def toSttSubscriptionRequest(
    isWelsh: Boolean
  ): SttSubscriptionRequest = {
    SttSubscriptionRequest(
      contactName = name,
      phoneNumber = Some(subscriptionRequestPhoneNumber),
      emailAddress = Some(email),
      address = toSttSubscriptionAddress(address),
      isWelsh = isWelsh
    )
  }

  def toSubscriptionRequest(
    agentRegime: AgentRegime,
    isWelsh: Boolean,
    countryNameOpt: Option[String] = None,
    asaAgentNameOpt: Option[String] = None
  ): Option[SubscriptionRequest] = {
    (agentRegime, address.countryCode != "GB", countryNameOpt, asaAgentNameOpt) match {
      case (PAYE, false, None, Some(asaAgentName)) => Some(toPayeSubscriptionRequest(asaAgentName, isWelsh))
      // TODO: 12793 Do we need to care about asaAgentName??
      //  TODO: 12793 agentName default to ASA Agent Name getOrElse ""
      case (STT, false, None, Some(asaAgentName)) => Some(toSttSubscriptionRequest(isWelsh))
      case (CT, _, Some(countryName), None) => Some(toCtSubscriptionRequest(countryName, isWelsh))
      case (SA, _, Some(countryName), None) => Some(toSaSubscriptionRequest(countryName, isWelsh))
      case (_, _, _, _) => None
    }
  }

}

object SubscriptionCyaData {
  def subscriptionJourneyToCyaData(
    journey: SubscriptionJourney,
    agentRegime: AgentRegime
  ): Option[SubscriptionCyaData] = {
    def getCustomAnswerOrAsaDetailsDefault[A](
      useCustom: Option[Boolean],
      customAnswer: Option[A],
      asaDetailsDefault: Option[A]
    ): Option[A] = {
      useCustom match {
        case Some(true) => customAnswer
        case Some(false) => asaDetailsDefault
        case None => None
      }
    }
    for {
      name <-
        agentRegime match {
          case PAYE | STT => journey.contactName
          case CT | SA =>
            getCustomAnswerOrAsaDetailsDefault(
              journey.useCustomBusinessName,
              journey.businessNameAnswer,
              journey.asaDetails.agencyName
            )
        }
      phoneNumber <- getCustomAnswerOrAsaDetailsDefault(
        journey.useCustomPhoneNumber,
        journey.phoneNumberAnswer,
        journey.asaDetails.agencyTelephone
      )
      email <- getCustomAnswerOrAsaDetailsDefault(
        journey.useCustomEmail,
        journey.emailAnswer,
        journey.asaDetails.agencyEmail
      )
      address <- getCustomAnswerOrAsaDetailsDefault(
        journey.useCustomAddress,
        journey.addressAnswer,
        journey.asaDetails.agencyAddress
      )
    } yield SubscriptionCyaData(
      name = name,
      phoneNumber = phoneNumber,
      email = email,
      address = address
    )
  }
}
