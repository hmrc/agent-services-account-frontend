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

package uk.gov.hmrc.agentservicesaccount.model.subscriptions

import org.scalatest.OptionValues
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import support.TestConstants
import uk.gov.hmrc.agentservicesaccount.forms.CommonValidators.CT_SA_EMAIL_MAX_LENGTH
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm
import uk.gov.hmrc.agentservicesaccount.models.*
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.CT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.PAYE
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.SA
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.SubscriptionJourney

class SubscriptionJourneySpec
extends AnyWordSpec
with Matchers
with OptionValues
with TestConstants {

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

  List(CT, SA).foreach(agentRegime => {
    s"SubscriptionJourney.isComplete - $agentRegime" should {
      "return true when required data is complete - custom Some(true)" in {
        val result = subscriptionFullJourney(agentRegime, customAnswers = true).isComplete(agentRegime)

        result shouldBe true
      }

      "return true when required data is complete - custom None" in {
        val result = subscriptionFullJourney(agentRegime, customAnswers = false).isComplete(agentRegime)

        result shouldBe true
      }

      "return false when required data is missing - custom Some(true)" in {
        val journey = SubscriptionJourney(
          asaDetails = emptyAgencyDetails,
          doYouAlreadyManage = Some(false),
          youMayNotNeedToApply = Some(false),
          useCustomBusinessName = Some(true),
          businessNameAnswer = None,
          useCustomPhoneNumber = Some(true),
          phoneNumberAnswer = None,
          useCustomEmail = Some(true),
          emailAnswer = None,
          useCustomAddress = Some(true),
          addressAnswer = None
        )

        val result = journey.isComplete(agentRegime)

        result shouldBe false
      }

      "return false when required data is missing - custom None" in {
        val journey = SubscriptionJourney(
          asaDetails = emptyAgencyDetails,
          useCustomBusinessName = None,
          businessNameAnswer = None,
          useCustomPhoneNumber = None,
          phoneNumberAnswer = None,
          useCustomEmail = None,
          emailAnswer = None,
          useCustomAddress = None,
          addressAnswer = None
        )

        val result = journey.isComplete(agentRegime)

        result shouldBe false
      }
    }

    s"SubscriptionJourney.agencyEmailValidForRegime - $agentRegime" should {
      "return true for an agency email shorter than the max length" in {
        val agencyEmail = "a".repeat(CT_SA_EMAIL_MAX_LENGTH - 1)
        val journey = subscriptionBaseJourney.copy(asaDetails = emptyAgencyDetails.copy(agencyEmail = Some(agencyEmail)))
        journey.agencyEmailValidForRegime(agentRegime) shouldBe true
      }

      "return true for an agency email length equal to the max length" in {
        val agencyEmail = "a".repeat(CT_SA_EMAIL_MAX_LENGTH)
        val journey = subscriptionBaseJourney.copy(asaDetails = emptyAgencyDetails.copy(agencyEmail = Some(agencyEmail)))
        journey.agencyEmailValidForRegime(agentRegime) shouldBe true
      }

      "return false for an agency email length longer than the max length" in {
        val agencyEmail = "a".repeat(CT_SA_EMAIL_MAX_LENGTH + 1)
        val journey = subscriptionBaseJourney.copy(asaDetails = emptyAgencyDetails.copy(agencyEmail = Some(agencyEmail)))
        journey.agencyEmailValidForRegime(agentRegime) shouldBe false
      }
    }

    s"SubscriptionJourney.addressValidForRegime (non-UK address) - $agentRegime" should {
      "return true for a valid address" in {
        val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(true), addressAnswer = Some(nonUkBusinessAddress))

        journey.addressValidForRegime(agentRegime) shouldBe true
      }

      "return false for an invalid address" in {
        val invalidNonUkAddress = nonUkBusinessAddress.copy(addressLine1 = "a".repeat(100))
        val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(true), addressAnswer = Some(invalidNonUkAddress))

        journey.addressValidForRegime(agentRegime) shouldBe false
      }
    }
  })

  List(PAYE, STT).foreach(agentRegime => {
    s"SubscriptionCyaData.isComplete - $agentRegime" should {
      "return true when required data is complete - custom Some(true)" in {
        val result = subscriptionFullJourney(agentRegime, customAnswers = true).isComplete(agentRegime)

        result shouldBe true
      }

      "return true when required data is complete - custom None" in {
        val result = subscriptionFullJourney(agentRegime, customAnswers = false).isComplete(agentRegime)

        result shouldBe true
      }

      "return false when required data is missing - custom Some(true)" in {
        val journey = SubscriptionJourney(
          asaDetails = emptyAgencyDetails,
          doYouAlreadyManage = Some(false),
          youMayNotNeedToApply = Some(false),
          useCustomBusinessName = Some(true),
          businessNameAnswer = None,
          useCustomPhoneNumber = Some(true),
          phoneNumberAnswer = None,
          useCustomEmail = Some(true),
          emailAnswer = None,
          useCustomAddress = Some(true),
          addressAnswer = None
        )

        val result = journey.isComplete(agentRegime)

        result shouldBe false
      }

      "return false when required data is missing - custom None" in {
        val journey = SubscriptionJourney(
          asaDetails = emptyAgencyDetails,
          useCustomBusinessName = None,
          businessNameAnswer = None,
          useCustomPhoneNumber = None,
          phoneNumberAnswer = None,
          useCustomEmail = None,
          emailAnswer = None,
          useCustomAddress = None,
          addressAnswer = None
        )

        val result = journey.isComplete(agentRegime)

        result shouldBe false
      }

      s"SubscriptionJourney.agencyEmailValidForRegime - $agentRegime" should {
        "return true for a short email" in {
          val agencyEmail = "a".repeat(CT_SA_EMAIL_MAX_LENGTH / 2)
          val journey = subscriptionBaseJourney.copy(asaDetails = emptyAgencyDetails.copy(agencyEmail = Some(agencyEmail)))
          journey.agencyEmailValidForRegime(agentRegime) shouldBe true
        }

        "return true for a long email" in {
          val agencyEmail = "a".repeat(CT_SA_EMAIL_MAX_LENGTH * 2)
          val journey = subscriptionBaseJourney.copy(asaDetails = emptyAgencyDetails.copy(agencyEmail = Some(agencyEmail)))
          journey.agencyEmailValidForRegime(agentRegime) shouldBe true
        }
      }
    }
  })

  List(
    CT,
    SA,
    PAYE,
    STT
  ).foreach(agentRegime => {
    s"SubscriptionJourney.addressValidForRegime (UK address) - $agentRegime" should {
      "return true for a valid address" in {
        val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(true), addressAnswer = Some(ukBusinessAddress))

        journey.addressValidForRegime(agentRegime) shouldBe true
      }

      "return false for an invalid address" in {
        val invalidUkAddress = ukBusinessAddress.copy(addressLine1 = "a".repeat(100))
        val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(true), addressAnswer = Some(invalidUkAddress))

        journey.addressValidForRegime(agentRegime) shouldBe false
      }

      if (agentRegime == STT) {
        val maxLengthSTTLine3 = ChangeSubscriptionAddressForm.maxLen(agentRegime, 3)
        "return true if line 3 and line 4 combined are less than max valid length" in {
          val cutIndex = Math.floor(maxLengthSTTLine3 / 2).toInt
          val address = ukBusinessAddress.copy(addressLine3 = Some("a".repeat(cutIndex)), addressLine4 = Some("a".repeat(maxLengthSTTLine3 - 2 - cutIndex)))
          val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(true), addressAnswer = Some(address))

          journey.addressValidForRegime(agentRegime) shouldBe true
        }

        "return true if line 3 and line 4 combined is equal to max valid length" in {
          val cutIndex = Math.floor(maxLengthSTTLine3 / 2).toInt
          val address = ukBusinessAddress.copy(addressLine3 = Some("a".repeat(cutIndex)), addressLine4 = Some("a".repeat(maxLengthSTTLine3 - 1 - cutIndex)))
          val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(true), addressAnswer = Some(address))

          journey.addressValidForRegime(agentRegime) shouldBe true
        }

        "return false if line 3 and line 4 combined are more than max valid length" in {
          val cutIndex = Math.floor(maxLengthSTTLine3 / 2).toInt
          val address = ukBusinessAddress.copy(addressLine3 = Some("a".repeat(cutIndex)), addressLine4 = Some("a".repeat(maxLengthSTTLine3 - cutIndex)))
          val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(true), addressAnswer = Some(address))

          journey.addressValidForRegime(agentRegime) shouldBe false
        }
      }
    }
  })

  List(CT, SA, PAYE).foreach(agentRegime => {
    s"SubscriptionJourney.addressForRegime - $agentRegime" should {
      "return address answer if useCustomAddress is true" in {
        val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(true), addressAnswer = Some(ukBusinessAddress))

        journey.addressForRegime(agentRegime) shouldBe Some(ukBusinessAddress)
      }

      "return ASA agency address if useCustomAddress is false" in {
        val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(false))

        journey.addressForRegime(agentRegime) shouldBe subscriptionAgencyDetails.agencyAddress
      }
    }
  })

  "SubscriptionJourney.addressForRegime - STT" should {
    "return address answer with combined line 3 and line 4 if useCustomAddress is true" in {
      val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(true), addressAnswer = Some(ukBusinessAddress))

      journey.addressForRegime(STT) shouldBe Some(ukBusinessAddress).map(_.withCombinedLine3And4)
    }

    "return ASA agency address with combined line 3 and line 4 if useCustomAddress is false" in {
      val journey = subscriptionBaseJourney.copy(useCustomAddress = Some(false))

      journey.addressForRegime(STT) shouldBe subscriptionAgencyDetails.agencyAddress.map(_.withCombinedLine3And4)
    }
  }

}
