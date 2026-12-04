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

import org.apache.commons.lang3.RandomStringUtils
import org.scalatest.EitherValues
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.data.Form
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm.*
import uk.gov.hmrc.agentservicesaccount.models.BusinessAddress
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.PAYE
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.SA
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT

class ChangeSubscriptionAddressFormSpec
extends AnyWordSpec
with Matchers
with EitherValues {

  private val regimes = Seq(PAYE, SA, STT)

  private val ukBusinessAddress = BusinessAddress(
    addressLine1 = "25 Any Street",
    addressLine2 = Some("Any District"),
    addressLine3 = None,
    addressLine4 = None,
    postalCode = Some("AA1 1AA"),
    countryCode = "GB"
  )

  private val nonUkBusinessAddress = BusinessAddress(
    addressLine1 = "25 Any Street",
    addressLine2 = Some("Any District"),
    addressLine3 = Some("Any Region"),
    addressLine4 = None,
    postalCode = None,
    countryCode = "FR"
  )

  private val validUkParams = ukBusinessAddress.toChangeSubscriptionAddressFormMapping

  private val validNonUkParams = nonUkBusinessAddress.toChangeSubscriptionAddressFormMapping

  private def businessAddressFromParams(params: Map[String, String]): BusinessAddress = BusinessAddress(
    addressLine1 = params.getOrElse(line1Key, ""),
    addressLine2 = params.get(line2Key),
    addressLine3 = params.get(line3Key),
    addressLine4 = params.get(line4Key),
    postalCode = params.get(postcodeKey),
    countryCode = params.getOrElse(countryCodeKey, "GB")
  )

  private def tooLong(
    regime: AgentRegime,
    row: Int
  ): String = RandomStringUtils.insecure().nextAlphanumeric(maxLen(regime, row) + 1)

  private def assertFieldErrors(
    validatedForm: Form[BusinessAddress],
    expectedErrors: Map[String, String]
  ): Unit = {
    validatedForm.hasErrors shouldBe true

    expectedErrors.foreach { case (field, message) =>
      withClue(s"Unexpected errors for $field: ${validatedForm.errors}") {
        validatedForm.error(field).get.message shouldBe message
      }
    }

    validatedForm.errors.map(_.key).distinct.sorted shouldBe expectedErrors.keys.toSeq.sorted
  }

  "ChangeSubscriptionAddressForm - uk address" should {
    "ukForm bind and unbind a valid UK address, checkUkAddressValid true" in {
      regimes.foreach { regime =>
        val form = ukForm(regime)

        form.bind(validUkParams).value shouldBe Some(ukBusinessAddress)

        form.mapping.unbind(ukBusinessAddress) shouldBe Map(
          line1Key -> "25 Any Street",
          line2Key -> "Any District",
          postcodeKey -> "AA1 1AA"
        )

        checkUkAddressValid(businessAddressFromParams(validUkParams), regime) shouldBe true
      }
    }

    "ukForm return required errors for the mandatory UK fields for each regime, checkUkAddressValid false" in {
      regimes.foreach { regime =>
        val params =
          validUkParams ++ Map(
            line1Key -> "",
            line2Key -> "",
            postcodeKey -> ""
          )
        assertFieldErrors(
          ukForm(regime).bind(params),
          Map(
            line1Key -> s"${regime.msgPrefix}.change-address.error.addressLine1.required",
            line2Key -> s"${regime.msgPrefix}.change-address.error.addressLine2.required",
            postcodeKey -> s"${regime.msgPrefix}.change-address.error.postcode.required"
          )
        )

        checkUkAddressValid(businessAddressFromParams(params), regime) shouldBe false
      }
    }

    "ukForm return PAYE length errors for all address lines at the same time, checkUkAddressValid false" in {
      val params =
        validUkParams ++ Map(
          line1Key -> tooLong(PAYE, 1),
          line2Key -> tooLong(PAYE, 2),
          line3Key -> tooLong(PAYE, 3),
          line4Key -> tooLong(PAYE, 4)
        )
      assertFieldErrors(
        ukForm(PAYE).bind(params),
        Map(
          line1Key -> s"${PAYE.msgPrefix}.change-address.error.addressLine1.length",
          line2Key -> s"${PAYE.msgPrefix}.change-address.error.addressLine2.length",
          line3Key -> s"${PAYE.msgPrefix}.change-address.error.addressLine3.length",
          line4Key -> s"${PAYE.msgPrefix}.change-address.error.addressLine4.length"
        )
      )

      checkUkAddressValid(businessAddressFromParams(params), PAYE) shouldBe false
    }

    "ukForm return non-PAYE length errors for all address lines at the same time, checkUkAddressValid false" in {
      val params =
        validUkParams ++ Map(
          line1Key -> tooLong(SA, 1),
          line2Key -> tooLong(SA, 2),
          line3Key -> tooLong(SA, 3),
          line4Key -> tooLong(SA, 4)
        )
      assertFieldErrors(
        ukForm(SA).bind(params),
        Map(
          line1Key -> s"${SA.msgPrefix}.change-address.error.addressLine1.length",
          line2Key -> s"${SA.msgPrefix}.change-address.error.addressLine2.length",
          line3Key -> s"${SA.msgPrefix}.change-address.error.addressLine3.length",
          line4Key -> s"${SA.msgPrefix}.change-address.error.addressLine4.length"
        )
      )

      checkUkAddressValid(businessAddressFromParams(params), SA) shouldBe false
    }

//    TODO: 12792 Alter this test??
    "ukForm return STT length errors for address line 4 > 0, checkUkAddressValid true" in {
      val params =
        validUkParams ++ Map(
          line4Key -> "a"
        )
      assertFieldErrors(
        ukForm(STT).bind(params),
        Map(
          line4Key -> "asa.agent-regime.stt.change-address.error.addressLine4.length"
        )
      )

      checkUkAddressValid(businessAddressFromParams(params), STT) shouldBe true
    }

    "ukForm return STT length errors for address line 3 + address line 4 > 40, checkUkAddressValid false" in {
      val params =
        validUkParams ++ Map(
          line3Key -> "a".repeat(20),
          line4Key -> "a".repeat(20)
        )
      assertFieldErrors(
        ukForm(STT).bind(params),
        Map(
          line4Key -> "asa.agent-regime.stt.change-address.error.addressLine4.length"
        )
      )

      checkUkAddressValid(businessAddressFromParams(params), STT) shouldBe false
    }

    "ukForm return PAYE invalid-character errors for all address lines at the same time, checkUkAddressValid false" in {
      val params =
        validUkParams ++ Map(
          line1Key -> "Bad&Line",
          line2Key -> "Bad&Line",
          line3Key -> "Bad&Line",
          line4Key -> "Bad&Line"
        )
      assertFieldErrors(
        ukForm(PAYE).bind(params),
        Map(
          line1Key -> s"${PAYE.msgPrefix}.change-address.error.addressLine1.invalid",
          line2Key -> s"${PAYE.msgPrefix}.change-address.error.addressLine2.invalid",
          line3Key -> s"${PAYE.msgPrefix}.change-address.error.addressLine3.invalid",
          line4Key -> s"${PAYE.msgPrefix}.change-address.error.addressLine4.invalid"
        )
      )

      checkUkAddressValid(businessAddressFromParams(params), PAYE) shouldBe false
    }

    "ukForm return non-PAYE invalid-character errors for all address lines at the same time, checkUkAddressValid false" in {
      val params =
        validUkParams ++ Map(
          line1Key -> "Bad!Line",
          line2Key -> "Bad!Line",
          line3Key -> "Bad!Line",
          line4Key -> "Bad!Line"
        )
      assertFieldErrors(
        ukForm(SA).bind(params),
        Map(
          line1Key -> s"${SA.msgPrefix}.change-address.error.addressLine1.invalid",
          line2Key -> s"${SA.msgPrefix}.change-address.error.addressLine2.invalid",
          line3Key -> s"${SA.msgPrefix}.change-address.error.addressLine3.invalid",
          line4Key -> s"${SA.msgPrefix}.change-address.error.addressLine4.invalid"
        )
      )

      checkUkAddressValid(businessAddressFromParams(params), SA) shouldBe false
    }

    "ukForm return postcode format errors for each regime, checkUkAddressValid false" in {
      regimes.foreach { regime =>
        val params = validUkParams + (postcodeKey -> "INVALID")
        assertFieldErrors(
          ukForm(regime).bind(params),
          Map(
            postcodeKey -> s"${regime.msgPrefix}.change-address.error.postcode.invalid"
          )
        )

        checkUkAddressValid(businessAddressFromParams(params), regime) shouldBe false
      }
    }
  }

  "ChangeSubscriptionAddressForm - non-uk address" should {
    "nonUkForm bind and unbind a valid non-UK address, checkUkAddressValid true" in {
      regimes.foreach { regime =>
        val form = nonUkForm(regime)

        form.bind(validNonUkParams).value shouldBe Some(nonUkBusinessAddress)

        form.mapping.unbind(nonUkBusinessAddress) shouldBe validNonUkParams

        checkNonUkAddressValid(businessAddressFromParams(validNonUkParams), regime) shouldBe true
      }
    }

    "nonUkForm return required errors for the mandatory non-UK fields for each regime, checkUkAddressValid false" in {
      regimes.foreach { regime =>
        val params =
          validNonUkParams ++ Map(
            line1Key -> "",
            line2Key -> "",
            line3Key -> "",
            countryCodeKey -> ""
          )
        assertFieldErrors(
          nonUkForm(regime).bind(params),
          Map(
            line1Key -> s"${regime.msgPrefix}.change-address.error.addressLine1.required",
            line2Key -> s"${regime.msgPrefix}.change-address.error.addressLine2.required",
            line3Key -> s"${regime.msgPrefix}.change-address.error.addressLine3.required",
            countryCodeKey -> s"${regime.msgPrefix}.change-address.error.country.required"
          )
        )

        checkNonUkAddressValid(businessAddressFromParams(params), regime) shouldBe false
      }
    }

    "nonUkForm return country code length errors for each regime, checkUkAddressValid false" in {
      regimes.foreach { regime =>
        val params = validNonUkParams + (countryCodeKey -> "FRA")
        assertFieldErrors(
          nonUkForm(regime).bind(params),
          Map(
            countryCodeKey -> s"${regime.msgPrefix}.change-address.error.country.required"
          )
        )

        checkNonUkAddressValid(businessAddressFromParams(params), regime) shouldBe false
      }
    }
  }

  "ChangeSubscriptionAddressForm - postcodeMapping" should {
    regimes.foreach { regime =>
      s"mapping a $regime post code" should {
        val mapping = postcodeMapping(regime)

        "handle valid postcodes" in {
          mapping.bind(Map("" -> "G1 1XQ")).value shouldBe "G1 1XQ"
          mapping.bind(Map("" -> "W12 7FW")).value shouldBe "W12 7FW"
          mapping.bind(Map("" -> "SW1A 2AA")).value shouldBe "SW1A 2AA"
          mapping.bind(Map("" -> "TF4 3TR")).value shouldBe "TF4 3TR"
          mapping.bind(Map("" -> "EC1A 1BB")).value shouldBe "EC1A 1BB"
          mapping.bind(Map("" -> "W1A 0AX")).value shouldBe "W1A 0AX"
          mapping.bind(Map("" -> "BFPO 1234")).value shouldBe "BFPO 1234"
        }

        "reject invalid postcodes" in {
          mapping.bind(Map("" -> "INVALID")).left.value should not be empty
          mapping.bind(Map("" -> "123456")).left.value should not be empty
          mapping.bind(Map("" -> "SW1A")).left.value should not be empty
          mapping.bind(Map("" -> "SW1A 2A")).left.value should not be empty
          mapping.bind(Map("" -> "")).left.value should not be empty
        }

      }
    }

  }

}
