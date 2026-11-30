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

package uk.gov.hmrc.agentservicesaccount.models

import play.api.libs.json.*
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm

case class BusinessAddress(
  addressLine1: String,
  addressLine2: Option[String],
  addressLine3: Option[String] = None,
  addressLine4: Option[String] = None,
  postalCode: Option[String],
  countryCode: String
) {

  def isUk: Boolean = countryCode == "GB"

  def toChangeSubscriptionAddressFormMapping: Map[String, String] = {
    if (isUk) {
      Map(
        ChangeSubscriptionAddressForm.line1Key -> addressLine1,
        ChangeSubscriptionAddressForm.line2Key -> addressLine2.getOrElse(""),
        ChangeSubscriptionAddressForm.line3Key -> addressLine3.getOrElse(""),
        ChangeSubscriptionAddressForm.line4Key -> addressLine4.getOrElse(""),
        ChangeSubscriptionAddressForm.postcodeKey -> postalCode.getOrElse("")
      )
    } else {
      Map(
        ChangeSubscriptionAddressForm.line1Key -> addressLine1,
        ChangeSubscriptionAddressForm.line2Key -> addressLine2.getOrElse(""),
        ChangeSubscriptionAddressForm.line3Key -> addressLine3.getOrElse(""),
        ChangeSubscriptionAddressForm.countryCodeKey -> countryCode
      )
    }
  }

}

object BusinessAddress {

  given OFormat[BusinessAddress] = Json.format

}
