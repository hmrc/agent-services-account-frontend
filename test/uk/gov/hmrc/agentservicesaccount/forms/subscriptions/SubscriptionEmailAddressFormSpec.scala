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

package uk.gov.hmrc.agentservicesaccount.forms.subscriptions

import org.scalatest.matchers.should.Matchers
import org.scalatest.prop.TableDrivenPropertyChecks
import org.scalatest.wordspec.AnyWordSpec
import play.api.i18n.Messages
import play.api.test.Helpers
import uk.gov.hmrc.agentservicesaccount.forms.CommonValidators.CT_SA_EMAIL_MAX_LENGTH
import uk.gov.hmrc.agentservicesaccount.forms.CommonValidators.PAYE_EMAIL_MAX_LENGTH
import uk.gov.hmrc.agentservicesaccount.forms.CommonValidators.STT_EMAIL_MAX_LENGTH
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.SubscriptionEmailAddressForm.*
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.EmailAddressFormValues

class SubscriptionEmailAddressFormSpec
extends AnyWordSpec
with Matchers
with TableDrivenPropertyChecks:

  private val emptyValue = ""
  private val validNewEmailAddress = "joe@bloggs.com"
  private val invalidNewEmailAddress = "{][.',"

  private implicit val messages: Messages = Helpers.stubMessages()

  private val regimesWithMaxLength = Table(
    ("agentRegime", "maxLength"),
    (AgentRegime.CT, CT_SA_EMAIL_MAX_LENGTH),
    (AgentRegime.SA, CT_SA_EMAIL_MAX_LENGTH),
    (AgentRegime.PAYE, PAYE_EMAIL_MAX_LENGTH),
    (AgentRegime.STT, STT_EMAIL_MAX_LENGTH)
  )

  private def emailOfLength(length: Int): String = "a".repeat(length - "@b.com".length) + "@b.com"

  forAll(regimesWithMaxLength):
    (
      agentRegime,
      maxLength
    ) =>
      s"form for $agentRegime" should:

        s"be successful when $emailAddressUseAsaDataKey true regardless of $emailAddressNewKey" in:
          List(
            emptyValue,
            validNewEmailAddress,
            invalidNewEmailAddress
          ).foreach: newEmail =>
            val params = Map(
              emailAddressUseAsaDataKey -> true.toString,
              emailAddressNewKey -> newEmail
            )

            form(agentRegime, "Agency Name").bind(params).value shouldBe Some(EmailAddressFormValues(useAsaData = true, None))

        s"be successful when $emailAddressUseAsaDataKey false and $emailAddressNewKey valid" in:
          val params = Map(
            emailAddressUseAsaDataKey -> false.toString,
            emailAddressNewKey -> validNewEmailAddress
          )

          form(agentRegime, "Agency Name").bind(params).value shouldBe Some(EmailAddressFormValues(useAsaData = false, Some(validNewEmailAddress)))

        s"be successful when $emailAddressNewKey is exactly the max length" in:
          val email = emailOfLength(maxLength)
          val params = Map(
            emailAddressUseAsaDataKey -> false.toString,
            emailAddressNewKey -> email
          )

          form(agentRegime, "Agency Name").bind(params).value shouldBe Some(EmailAddressFormValues(useAsaData = false, Some(email)))

        s"be successful when $emailAddressNewKey is the shortest valid email" in:
          val params = Map(
            emailAddressUseAsaDataKey -> false.toString,
            emailAddressNewKey -> "@"
          )

          form(agentRegime, "Agency Name").bind(params).value shouldBe Some(EmailAddressFormValues(useAsaData = false, Some("@")))

        s"error when $emailAddressUseAsaDataKey empty" in:
          List(
            emptyValue,
            validNewEmailAddress,
            invalidNewEmailAddress
          ).foreach: newEmail =>
            val params = Map(
              emailAddressUseAsaDataKey -> emptyValue,
              emailAddressNewKey -> newEmail
            )

            val validatedForm = form(agentRegime, "Agency Name").bind(params)
            validatedForm.hasErrors shouldBe true
            validatedForm.error(emailAddressUseAsaDataKey).get.message shouldBe s"${agentRegime.msgPrefix}.email-address.use-asa.error.required"
            validatedForm.errors.length shouldBe 1

        s"error when $emailAddressUseAsaDataKey false and $emailAddressNewKey empty" in:
          val params = Map(
            emailAddressUseAsaDataKey -> false.toString,
            emailAddressNewKey -> emptyValue
          )

          val validatedForm = form(agentRegime, "Agency Name").bind(params)
          validatedForm.hasErrors shouldBe true
          validatedForm.error(emailAddressNewKey).get.message shouldBe s"${agentRegime.msgPrefix}.email-address.input.error.empty"
          validatedForm.errors.length shouldBe 1

        s"error when $emailAddressUseAsaDataKey false and $emailAddressNewKey is one character over the max length" in:
          val params = Map(
            emailAddressUseAsaDataKey -> false.toString,
            emailAddressNewKey -> emailOfLength(maxLength + 1)
          )

          val validatedForm = form(agentRegime, "Agency Name").bind(params)
          validatedForm.hasErrors shouldBe true
          validatedForm.error(emailAddressNewKey).get.message shouldBe s"${agentRegime.msgPrefix}.email-address.input.error.length"
          validatedForm.errors.length shouldBe 1

        s"error when $emailAddressUseAsaDataKey false and $emailAddressNewKey has no @ symbol" in:
          val params = Map(
            emailAddressUseAsaDataKey -> false.toString,
            emailAddressNewKey -> invalidNewEmailAddress
          )

          val validatedForm = form(agentRegime, "Agency Name").bind(params)
          validatedForm.hasErrors shouldBe true
          validatedForm.error(emailAddressNewKey).get.message shouldBe s"${agentRegime.msgPrefix}.email-address.input.error.invalid"
          validatedForm.errors.length shouldBe 1

        "unbind EmailAddressFormValues" in:
          val unboundForm = form(agentRegime, "Agency Name").mapping.unbind(EmailAddressFormValues(useAsaData = true, Some(validNewEmailAddress)))

          unboundForm shouldBe Map(
            emailAddressUseAsaDataKey -> true.toString,
            emailAddressNewKey -> validNewEmailAddress
          )
