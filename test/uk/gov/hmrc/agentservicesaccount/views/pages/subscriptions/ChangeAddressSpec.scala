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

package uk.gov.hmrc.agentservicesaccount.views.pages.subscriptions

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.scalatest.matchers.must.Matchers.*
import play.api.data.Form
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm.countryCodeKey
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm.line1Key
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm.line2Key
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm.line3Key
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm.line4Key
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm.postcodeKey
import uk.gov.hmrc.agentservicesaccount.models.BusinessAddress
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.CT
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime.STT
import uk.gov.hmrc.agentservicesaccount.views.ViewBaseSpec
import uk.gov.hmrc.agentservicesaccount.views.html.pages.subscriptions.change_address

class ChangeAddressSpec
extends ViewBaseSpec {

  private val view: change_address = inject[change_address]

  private val agentRegime = CT

  private val agentRegimePrefix = agentRegime.msgPrefix

  private val ukBusinessAddress = BusinessAddress(
    addressLine1 = "25 Any Street",
    addressLine2 = Some("Any District"),
    addressLine3 = Some("Anytown"),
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

  private val ukAddressForm: Form[BusinessAddress] = ChangeSubscriptionAddressForm.ukForm(agentRegime)
  private val nonUkAddressForm: Form[BusinessAddress] = ChangeSubscriptionAddressForm.nonUkForm(agentRegime)

  private val ukAddressFormWithPostCodeError: Form[BusinessAddress] = ukAddressForm.withError(
    key = postcodeKey,
    message = messages(s"$agentRegimePrefix.change-address.error.postcode.required")
  )

  private val nonUkAddressFormWithCountryCodeError: Form[BusinessAddress] = nonUkAddressForm.withError(
    key = countryCodeKey,
    message = messages(s"$agentRegimePrefix.change-address.error.country.required")
  )

  def render(
    form: Form[BusinessAddress],
    agentRegime: AgentRegime = agentRegime,
    isUk: Boolean,
    isInvalid: Boolean
  ): Document = Jsoup.parse(
    view(
      form,
      agentRegime,
      isUk,
      isInvalid
    )(
      messages,
      fakeRequest,
      appConfig
    ).body
  )

  private val title: String = messages(s"$agentRegimePrefix.change-address.title")

  "change_address" when {

    def testServiceStaticContent(doc: Document): Unit = {

      "have the correct service name text" in {
        doc.select(".govuk-service-navigation__text").first.text() mustBe "Agent services account"
      }
      "have the correct sign out link" in {
        doc.select(".hmrc-sign-out-nav__link").first.text() mustBe "Sign out"
        doc.select(".hmrc-sign-out-nav__link").first.attr("href") mustBe "/agent-services-account/sign-out"
      }
      "have the correct back link" in {
        doc.select(".govuk-back-link").first.text() mustBe "Back"
        doc.select(".govuk-back-link").first.attr("href") mustBe "#"
      }
    }

    def testPageStaticContent(doc: Document): Unit = {

      "have the correct h1 heading and introduction" in {
        doc.select("h1").first.text() mustBe title
      }

      "have the correct continue button" in {
        doc.select(".govuk-button").first.text() mustBe "Continue"
      }
    }

    "first viewing page" should {

      val doc: Document = render(
        ukAddressForm,
        isUk = true,
        isInvalid = false
      )

      testServiceStaticContent(doc)

      testPageStaticContent(doc)

      "display the correct page title - isInvalid false" in {
        doc.title() mustBe s"$title - Agent services account - GOV.UK"
      }

      "display the correct page title - isInvalid true" in {
        val isInvalidDoc: Document = render(
          ukAddressForm,
          isUk = true,
          isInvalid = true
        )
        isInvalidDoc.title() mustBe s"${messages(s"$agentRegimePrefix.change-address.title.invalid")} - Agent services account - GOV.UK"
      }

      def testAddressLineFormGroup(
        addressFormGroup: Element,
        labelKey: String,
        formKey: String,
        agentRegimePrefix: String = agentRegimePrefix
      ) = {
        addressFormGroup.hasClass("govuk-character-count") mustBe true
        addressFormGroup.select(".govuk-label").text() mustBe messages(s"$agentRegimePrefix.change-address.$labelKey")
        addressFormGroup.select("textarea").attr("name") mustBe formKey
      }

      "display the correct inputs for UK addresses" in {
        val pageFormGroups = doc.select(".govuk-form-group")
        pageFormGroups.size() mustBe 5
        testAddressLineFormGroup(
          pageFormGroups.get(0),
          "line1.label",
          line1Key
        )
        testAddressLineFormGroup(
          pageFormGroups.get(1),
          "line2.label",
          line2Key
        )
        testAddressLineFormGroup(
          pageFormGroups.get(2),
          "line3.label.optional",
          line3Key
        )
        testAddressLineFormGroup(
          pageFormGroups.get(3),
          "line4.label.optional",
          line4Key
        )
        val postcodeFormGroup = pageFormGroups.get(4)
        postcodeFormGroup.hasClass("govuk-character-count") mustBe false
        postcodeFormGroup.select(".govuk-label").text() mustBe messages(s"$agentRegimePrefix.change-address.postcode.label")
        postcodeFormGroup.select("input").attr("name") mustBe postcodeKey
      }

      "display the correct inputs for non-UK addresses" in {
        val nonUkDoc = render(
          nonUkAddressForm,
          isUk = false,
          isInvalid = false
        )
        val pageFormGroups = nonUkDoc.select(".govuk-form-group")
        pageFormGroups.size() mustBe 4
        testAddressLineFormGroup(
          pageFormGroups.get(0),
          "line1.label",
          line1Key
        )
        testAddressLineFormGroup(
          pageFormGroups.get(1),
          "line2.label",
          line2Key
        )
        testAddressLineFormGroup(
          pageFormGroups.get(2),
          "line3.label",
          line3Key
        )
        val countryCodeFormGroup = pageFormGroups.get(3)
        countryCodeFormGroup.hasClass("govuk-character-count") mustBe false
        countryCodeFormGroup.select(".govuk-label").text() mustBe messages(s"$agentRegimePrefix.change-address.country.label")
        countryCodeFormGroup.select("select").attr("name") mustBe countryCodeKey
      }

      "display the correct inputs for UK addresses - STT" in {
        val agentRegime = STT
        val agentRegimePrefix = agentRegime.msgPrefix
        val sttUkAddressForm: Form[BusinessAddress] = ChangeSubscriptionAddressForm.ukForm(agentRegime)
        val sttDoc: Document = render(
          sttUkAddressForm,
          agentRegime,
          isUk = true,
          isInvalid = false
        )
        val pageFormGroups = sttDoc.select(".govuk-form-group")
        pageFormGroups.size() mustBe 4
        testAddressLineFormGroup(
          pageFormGroups.get(0),
          "line1.label",
          line1Key,
          agentRegimePrefix
        )
        testAddressLineFormGroup(
          pageFormGroups.get(1),
          "line2.label",
          line2Key,
          agentRegimePrefix
        )
        testAddressLineFormGroup(
          pageFormGroups.get(2),
          "line3.label.optional",
          line3Key,
          agentRegimePrefix
        )
        val postcodeFormGroup = pageFormGroups.get(3)
        postcodeFormGroup.hasClass("govuk-character-count") mustBe false
        postcodeFormGroup.select(".govuk-label").text() mustBe messages(s"$agentRegimePrefix.change-address.postcode.label")
        postcodeFormGroup.select("input").attr("name") mustBe postcodeKey
      }
    }

    "UK form is submitted with postcode errors should" should {

      val doc: Document = render(
        ukAddressFormWithPostCodeError,
        isUk = true,
        isInvalid = false
      )

      testServiceStaticContent(doc)

      testPageStaticContent(doc)

      "display error prefix on page title" in {
        doc.title() mustBe s"Error: $title - Agent services account - GOV.UK"
      }

      "display correct error summary link" in {
        val errorLink: Element = doc.select(".govuk-error-summary__list a").first()
        errorLink.text() mustBe messages(s"$agentRegimePrefix.change-address.error.postcode.required")
        errorLink.attr("href") mustBe s"#$postcodeKey"
      }

      "display error styling on form" in {
        doc.select(".govuk-form-group--error").size() mustBe 1
      }

      "display error message on form" in {
        doc.select(".govuk-error-message").text() mustBe s"Error: ${messages(s"$agentRegimePrefix.change-address.error.postcode.required")}"
      }
    }

    "non-UK form is submitted with country code errors should" should {

      val doc: Document = render(
        nonUkAddressFormWithCountryCodeError,
        isUk = false,
        isInvalid = false
      )

      testServiceStaticContent(doc)

      testPageStaticContent(doc)

      "display error prefix on page title" in {
        doc.title() mustBe s"Error: $title - Agent services account - GOV.UK"
      }

      "display correct error summary link" in {
        val errorLink: Element = doc.select(".govuk-error-summary__list a").first()
        errorLink.text() mustBe messages(s"$agentRegimePrefix.change-address.error.country.required")
        errorLink.attr("href") mustBe s"#$countryCodeKey"
      }

      "display error styling on form" in {
        doc.select(".govuk-form-group--error").size() mustBe 1
      }

      "display error message on form" in {
        doc.select(".govuk-error-message").text() mustBe s"Error: ${messages(s"$agentRegimePrefix.change-address.error.country.required")}"
      }
    }

  }

}
