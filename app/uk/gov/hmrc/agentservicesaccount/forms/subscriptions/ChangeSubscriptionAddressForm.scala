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

package uk.gov.hmrc.agentservicesaccount.forms.subscriptions

import play.api.data.Form
import play.api.data.Forms.*
import uk.gov.hmrc.agentservicesaccount.forms.CommonValidators.trimmedText
import uk.gov.hmrc.agentservicesaccount.models.BusinessAddress
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.CT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.PAYE
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.SA
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT

object ChangeSubscriptionAddressForm {

  val line1Key = "addressLine1"
  val line2Key = "addressLine2"
  val line3Key = "addressLine3"
  val line4Key = "addressLine4"
  val postcodeKey = "postcode"
  val countryCodeKey = "countryCode"

  private def lineRegex(agentRegime: AgentRegime): String =
    if (agentRegime == PAYE)
      "^[a-zA-Z0-9 .,()!@-]*$"
    else
      "^[a-zA-Z0-9 ()&‘/,.-]*$"

  private val PAYE_MAX_LINE_LENGTH = 35
  private val CT_SA_MAX_LINE_LENGTH = 28
  private val CT_SA_MAX_LINE_4_LENGTH = 18
  private val STT_MAX_LINE_1_LENGTH = 60
  private val STT_MAX_LINE_LENGTH = 40

  def maxLen(
    agentRegime: AgentRegime,
    row: Int,
    viaCheckAddressValid: Boolean = false
  ): Int =
    agentRegime match
      case PAYE => PAYE_MAX_LINE_LENGTH
      case CT | SA =>
        if (row == 4)
          CT_SA_MAX_LINE_4_LENGTH
        else
          CT_SA_MAX_LINE_LENGTH
      case STT =>
        row match
          case 1 => STT_MAX_LINE_1_LENGTH
//          TODO: 12792 Is this just 0?
          case 4 if !viaCheckAddressValid => 0
          case _ => STT_MAX_LINE_LENGTH

  def maxLineLengths(agentRegime: AgentRegime): List[Int] = (1 to 4).map(maxLen(agentRegime, _)).toList

  private def lineMapping(
    agentRegime: AgentRegime,
    row: Int,
    viaCheckAddressValid: Boolean = false
  ) = {
    val maxLength = maxLen(
      agentRegime,
      row,
      viaCheckAddressValid
    )
    trimmedText
      .verifying(s"${agentRegime.msgPrefix}.change-address.error.addressLine$row.required", _.nonEmpty)
      .verifying(s"${agentRegime.msgPrefix}.change-address.error.addressLine$row.length", _.length <= maxLength)
      .verifying(s"${agentRegime.msgPrefix}.change-address.error.addressLine$row.invalid", _.matches(lineRegex(agentRegime)))
  }

  private[subscriptions] def postcodeMapping(agentRegime: AgentRegime) = {
    val postcodeRegex = """^[A-Z]{1,2}[0-9][0-9A-Z]?\s?[0-9][A-Z]{2}$|BFPO\s?[0-9]{1,5}$""".r
    trimmedText
      .verifying(s"${agentRegime.msgPrefix}.change-address.error.postcode.required", _.nonEmpty)
      .verifying(s"${agentRegime.msgPrefix}.change-address.error.postcode.invalid", postcodeRegex.matches)
  }

  private def countryCodeMapping(agentRegime: AgentRegime) = {
    trimmedText
      .verifying(s"${agentRegime.msgPrefix}.change-address.error.country.required", _.nonEmpty)
      .verifying(s"${agentRegime.msgPrefix}.change-address.error.country.required", _.length == 2)
  }

  private def ukFormMapping(
    agentRegime: AgentRegime,
    viaCheckAddressValid: Boolean = false
  ) =
    mapping(
      line1Key -> lineMapping(agentRegime, 1),
      line2Key -> lineMapping(agentRegime, 2),
      line3Key -> optional(lineMapping(agentRegime, 3)),
      line4Key -> optional(lineMapping(
        agentRegime,
        4,
        viaCheckAddressValid
      )),
      postcodeKey -> postcodeMapping(agentRegime)
    )(BusinessAddress.ukFormApply)(BusinessAddress.ukFormUnapply)

  private def nonUkFormMapping(agentRegime: AgentRegime) =
    mapping(
      line1Key -> lineMapping(agentRegime, 1),
      line2Key -> lineMapping(agentRegime, 2),
      line3Key -> lineMapping(agentRegime, 3),
      countryCodeKey -> countryCodeMapping(agentRegime)
    )(BusinessAddress.nonUkFormApply)(BusinessAddress.nonUkFormUnapply)

  // To use when the user chooses to edit a UK address from CYA
  def ukForm(agentRegime: AgentRegime): Form[BusinessAddress] = Form(ukFormMapping(agentRegime))

  // To use when the user chooses to edit a non-UK address from CYA
  def nonUkForm(agentRegime: AgentRegime): Form[BusinessAddress] = Form(nonUkFormMapping(agentRegime))

  private def simpleFormFold(form: Form[BusinessAddress]): Boolean = form.fold(_ => false, _ => true)

  // To use when ALF (or agency details) returns a UK address that will not pass submission validation
  def checkUkAddressValid(
    address: BusinessAddress,
    agentRegime: AgentRegime
  ): Boolean = {
//    TODO: 12792 Can I remove (and viaCheckAddressValid)
    val sttLine3And4TooLong: BusinessAddress => Boolean =
      agentRegime == STT && _.combinedLine3And4.getOrElse("").length > STT_MAX_LINE_LENGTH
    val form = Form(ukFormMapping(agentRegime, viaCheckAddressValid = true).verifying(!sttLine3And4TooLong(_)))
      .bind(address.toChangeSubscriptionAddressFormMapping)
    simpleFormFold(form)
  }

  // To use when ALF (or agency details) returns a non-UK address that will not pass submission validation
  def checkNonUkAddressValid(
    address: BusinessAddress,
    agentRegime: AgentRegime
  ): Boolean = {
    val form = Form(nonUkFormMapping(agentRegime)).bind(address.toChangeSubscriptionAddressFormMapping)
    simpleFormFold(form)
  }

}
