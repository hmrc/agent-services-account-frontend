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

package uk.gov.hmrc.agentservicesaccount.controllers.subscriptions

import play.api.i18n.I18nSupport
import play.api.mvc.Action
import play.api.mvc.AnyContent
import play.api.mvc.MessagesControllerComponents
import uk.gov.hmrc.agentservicesaccount.actions.Actions
import uk.gov.hmrc.agentservicesaccount.config.AppConfig
import uk.gov.hmrc.agentservicesaccount.controllers.ToFuture
import uk.gov.hmrc.agentservicesaccount.controllers.routes
import uk.gov.hmrc.agentservicesaccount.models.subscriptions.AgentRegime
import uk.gov.hmrc.agentservicesaccount.views.html.pages.subscriptions.confirmation_submitted
import uk.gov.hmrc.agentservicesaccount.views.html.pages.subscriptions.confirmation_subscribed
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendController

import javax.inject.Inject
import javax.inject.Singleton
import scala.concurrent.Future

@Singleton
class ConfirmationController @Inject() (implicit
  appConfig: AppConfig,
  actions: Actions,
  confirmationSubmitted: confirmation_submitted,
  confirmationSubscribed: confirmation_subscribed,
  cc: MessagesControllerComponents
)
extends FrontendController(cc)
with I18nSupport {
  def showConfirmationPage(agentRegime: AgentRegime): Action[AnyContent] = actions.authActionWithSubscriptionJourney(agentRegime).async { implicit request =>
    val journey = request.subscriptionJourney
    val submittedConfirmationRegimes =
      !List(
        AgentRegime.CT,
        AgentRegime.PAYE,
        AgentRegime.SA
      ).contains(agentRegime)

    if (journey.isSubmitted && submittedConfirmationRegimes) {
      Ok(confirmationSubscribed(agentRegime, request.agentInfo.agentInformation.agentCode.getOrElse(""))).toFuture
    }
    else if (journey.isSubmitted) {
      Ok(confirmationSubmitted()).toFuture
    }
    else {
      Future.successful(Redirect(routes.AgentServicesController.root()))
    }
  }
}
