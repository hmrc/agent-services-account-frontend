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

package uk.gov.hmrc.agentservicesaccount.controllers.subscriptions

import play.api.i18n.I18nSupport
import play.api.i18n.Lang
import play.api.libs.json.*
import play.api.mvc.*
import uk.gov.hmrc.agentservicesaccount.actions.Actions
import uk.gov.hmrc.agentservicesaccount.config.AppConfig
import uk.gov.hmrc.agentservicesaccount.connectors.AddressLookupConnector
import uk.gov.hmrc.agentservicesaccount.controllers.*
import uk.gov.hmrc.agentservicesaccount.controllers.subscriptions.util.NextPageSelector.addressLookupFinish
import uk.gov.hmrc.agentservicesaccount.controllers.subscriptions.util.NextPageSelector.getNextPage
import uk.gov.hmrc.agentservicesaccount.forms.subscriptions.ChangeSubscriptionAddressForm.maxLineLengths
import uk.gov.hmrc.agentservicesaccount.models.BusinessAddress
import uk.gov.hmrc.agentservicesaccount.models.addresslookup.*
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.services.SessionCacheService
import uk.gov.hmrc.agentservicesaccount.utils.RequestAwareLogging
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendController

import javax.inject.*
import scala.concurrent.ExecutionContext
import scala.concurrent.Future

@Singleton
class AddressLookupController @Inject() (
  actions: Actions,
  val sessionCacheService: SessionCacheService,
  alfConnector: AddressLookupConnector
)(implicit
  appConfig: AppConfig,
  cc: MessagesControllerComponents,
  val ec: ExecutionContext
)
extends FrontendController(cc)
with I18nSupport
with RequestAwareLogging {

  private def alfJourneyLanguageLabels(agentRegime: AgentRegime)(implicit lang: Lang): JsObject = {
    val agentRegimePrefix = agentRegime.msgPrefix
    val editPageLabels = Json.obj(
      "title" -> messagesApi(s"$agentRegimePrefix.alf.edit.title"),
      "heading" -> messagesApi(s"$agentRegimePrefix.alf.edit.heading"),
      "townLabel" -> messagesApi(s"$agentRegimePrefix.alf.edit.townLabel")
    )
    Json.obj(
      "countryPickerLabels" -> Json.obj(
        "title" -> messagesApi(s"$agentRegimePrefix.alf.country-picker.title"),
        "heading" -> messagesApi(s"$agentRegimePrefix.alf.country-picker.heading"),
        "countryLabel" -> ""
      ),
      "lookupPageLabels" -> Json.obj(
        "title" -> messagesApi(s"$agentRegimePrefix.alf.lookup.title"),
        "heading" -> messagesApi(s"$agentRegimePrefix.alf.lookup.heading"),
        "postcodeLabel" -> messagesApi(s"$agentRegimePrefix.alf.lookup.postcode.label")
      ),
      "selectPageLabels" -> Json.obj(
        "title" -> messagesApi(s"$agentRegimePrefix.alf.select.title")
      ),
      "editPageLabels" -> editPageLabels,
      "international" -> Json.obj(
        "editPageLabels" -> editPageLabels
      ),
      "confirmPageLabels" -> Json.obj(
        "title" -> messagesApi(s"$agentRegimePrefix.alf.confirm.title")
      )
    )
  }

  def startAddressLookup(agentRegime: AgentRegime): Action[AnyContent] = actions.authActionWithSubscriptionJourney(agentRegime).async { implicit request =>
    val continueUrl: String = {
      val useAbsoluteUrls = appConfig.addressLookupBaseUrl.contains("localhost")
      val call = subscriptions.routes.AddressLookupController.finishAddressLookup(None, agentRegime)
      if (useAbsoluteUrls)
        call.absoluteURL()
      else
        call.url
    }

    val mandatoryFieldsConfig = MandatoryFieldsConfig(
      addressLine1 = Some(true),
      addressLine2 = Some(true),
      addressLine3 = Some(true),
      town = Some(false),
      postcode =
        if (agentRegime.ukOnly)
          Some(true)
        else
          None
    )

    val MIN_POSSIBLE_ALF_MAX_LENGTH = 35
    val maxLineLengthsForAgentRegime: List[Int] = maxLineLengths(agentRegime)

    val manualAddressEntryConfig = ManualAddressEntryConfig(
//      NOTE: 35 is min max length value that you can set with ALF. Our API for CT/SA requires 28 for lines1,2,3 and 18 for town
      line1MaxLength = Some(Math.max(MIN_POSSIBLE_ALF_MAX_LENGTH, maxLineLengthsForAgentRegime(0))),
      line2MaxLength = Some(Math.max(MIN_POSSIBLE_ALF_MAX_LENGTH, maxLineLengthsForAgentRegime(1))),
      line3MaxLength = Some(Math.max(MIN_POSSIBLE_ALF_MAX_LENGTH, maxLineLengthsForAgentRegime(2))),
      townMaxLength = Some(Math.max(MIN_POSSIBLE_ALF_MAX_LENGTH, maxLineLengthsForAgentRegime(3))),
      mandatoryFields = Some(mandatoryFieldsConfig),
      showOrganisationName = Some(false)
    )

    val alfJourneyConfig = JourneyConfigV2(
      options = JourneyOptions(
        continueUrl = continueUrl,
        manualAddressEntryConfig = Some(manualAddressEntryConfig),
        ukMode = Some(agentRegime.ukOnly)
      ),
      version = 2,
      labels = Some(JourneyLabels(
        en = Some(alfJourneyLanguageLabels(agentRegime)(Lang("en"))),
        cy = Some(alfJourneyLanguageLabels(agentRegime)(Lang("cy")))
      ))
    )

    alfConnector.init(alfJourneyConfig).map { addressLookupJourneyStartUrl =>
      Redirect(addressLookupJourneyStartUrl)
    }
  }

  def finishAddressLookup(
    id: Option[String],
    agentRegime: AgentRegime
  ): Action[AnyContent] = actions.authActionWithSubscriptionJourney(agentRegime).async { implicit request =>
    val journey = request.subscriptionJourney

    id match {
      case None => Future.successful(BadRequest)
      case Some(addressJourneyId) =>
        for {
          confirmedAddressResponse <- alfConnector.getAddress(addressJourneyId)
          newBusinessAddress = BusinessAddress(
            addressLine1 = confirmedAddressResponse.address.lines.get.head,
            addressLine2 = confirmedAddressResponse.address.lines.flatMap(_.drop(1).headOption),
            addressLine3 = confirmedAddressResponse.address.lines.flatMap(_.drop(2).headOption),
            addressLine4 = confirmedAddressResponse.address.lines.flatMap(_.drop(3).headOption),
            postalCode = confirmedAddressResponse.address.postcode,
            countryCode = confirmedAddressResponse.address.country.map(_.code).get
          )
          updatedJourney = journey.copy(
            useCustomAddress = Some(true),
            addressAnswer = Some(newBusinessAddress)
          )
          _ <- sessionCacheService.put(agentRegime.subscriptionJourneyKey, updatedJourney)
        } yield {
          Redirect(getNextPage(
            addressLookupFinish,
            Some(updatedJourney),
            agentRegime
          ))
        }
    }
  }

}
