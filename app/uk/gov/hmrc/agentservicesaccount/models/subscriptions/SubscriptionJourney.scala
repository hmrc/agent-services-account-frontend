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

import play.api.data.Form
import play.api.libs.json.Json
import play.api.libs.json.OFormat
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm
import uk.gov.hmrc.agentservicesaccount.models.AgencyDetails
import uk.gov.hmrc.agentservicesaccount.models.BusinessAddress
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.CT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.PAYE
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.SA
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT

case class SubscriptionJourney(
  asaDetails: AgencyDetails,
  doYouAlreadyManage: Option[Boolean] = None,
  youMayNotNeedToApply: Option[Boolean] = None,
  contactName: Option[String] = None,
  useCustomBusinessName: Option[Boolean] = None,
  businessNameAnswer: Option[String] = None,
  useCustomPhoneNumber: Option[Boolean] = None,
  phoneNumberAnswer: Option[String] = None,
  useCustomEmail: Option[Boolean] = None,
  emailAnswer: Option[String] = None,
  useCustomAddress: Option[Boolean] = None,
  addressAnswer: Option[BusinessAddress] = None,
  isSubmitted: Boolean = false
) {

  private def answerComplete(
    booleanField: Option[Boolean],
    newAnswerField: Option[?]
  ): Boolean = {
    (booleanField, newAnswerField) match {
      case (Some(false), _) => true
      case (Some(true), Some(_)) => true
      case _ => false
    }
  }

  def isComplete(agentRegime: AgentRegime): Boolean = {
    val nameComplete =
      agentRegime match {
        case PAYE | STT => contactName.isDefined
        case CT | SA => answerComplete(useCustomBusinessName, businessNameAnswer)
      }
    val pnComplete = answerComplete(useCustomPhoneNumber, phoneNumberAnswer)
    val eaComplete = answerComplete(useCustomEmail, emailAnswer)
    val addressComplete = answerComplete(useCustomAddress, addressAnswer) && addressValidForRegime(agentRegime)
    nameComplete && pnComplete && eaComplete && addressComplete
  }

//  TODO: 12792 Implement for STT and update note - need to merge in line 3 and 4 for STT if invalid
  // This is needed because address validation rules differ between ALF, ASA and the agent regimes,
  // so any selection of address (custom or ALF) must be validated against the regime-specific rules
  def addressValidForRegime(agentRegime: AgentRegime): Boolean = {
    val optAddress =
      if (useCustomAddress.contains(true))
        addressAnswer
      else
        asaDetails.agencyAddress
//        TODO: 12792 Implement for STT
    def simpleFormFold(form: Form[BusinessAddress]): Boolean = form.fold(_ => false, _ => true)
    (agentRegime.ukOnly, optAddress) match {
//      case (STT, Some(address)) if address.isUk =>
      case (_, Some(address)) if address.isUk =>
        simpleFormFold(ChangeSubscriptionAddressForm.ukForm(agentRegime).bind(
          address.toChangeSubscriptionAddressFormMapping
        ))
      case (false, Some(address)) if !address.isUk =>
        simpleFormFold(ChangeSubscriptionAddressForm.nonUkForm(agentRegime).bind(
          address.toChangeSubscriptionAddressFormMapping
        ))
      case _ => false
    }
  }

}

object SubscriptionJourney {
  implicit val format: OFormat[SubscriptionJourney] = Json.format[SubscriptionJourney]
}
