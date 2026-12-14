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

package uk.gov.hmrc.agentservicesaccount.controllers.internal

import play.api.http.HeaderNames
import play.api.mvc.*
import uk.gov.hmrc.agentservicesaccount.config.AppConfig
import uk.gov.hmrc.agentservicesaccount.services.ObjectStoreService
import uk.gov.hmrc.agentservicesaccount.utils.RequestAwareLogging
import uk.gov.hmrc.auth.core.AuthProvider.PrivilegedApplication
import uk.gov.hmrc.auth.core.AuthProviders
import uk.gov.hmrc.auth.core.AuthorisationException
import uk.gov.hmrc.auth.core.AuthorisedFunctions
import uk.gov.hmrc.auth.core.Enrolment
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendController
import uk.gov.hmrc.play.http.HeaderCarrierConverter

import java.time.ZoneOffset.UTC
import javax.inject.Inject
import javax.inject.Singleton
import scala.concurrent.ExecutionContext
import scala.concurrent.Future

@Singleton
class EvidenceDownloadController @Inject() (
  cc: MessagesControllerComponents,
  af: AuthorisedFunctions,
  appConfig: AppConfig,
  objectStoreService: ObjectStoreService
)(implicit val ec: ExecutionContext)
extends FrontendController(cc)
with RequestAwareLogging:

  def download(fileReference: String) = Action.async:
    implicit request =>
      given HeaderCarrier = HeaderCarrierConverter.fromRequest(request)
      af.authorised((Enrolment(appConfig.strideRoleAmls) or Enrolment(appConfig.strideRoleSmu)) and AuthProviders(PrivilegedApplication)).apply:
        objectStoreService.getEvidenceFile(fileReference).map {
          case Some(file) =>
            Ok.streamed(
              content = file.content,
              contentLength = Some(file.metadata.contentLength),
              contentType = Some(file.metadata.contentType)
            )
              .withHeaders(HeaderNames.CONTENT_MD5 -> file.metadata.contentMd5.value)
              .withDateHeaders(HeaderNames.LAST_MODIFIED -> file.metadata.lastModified.atZone(UTC))
          case None => NotFound
        }
          .recoverWith {
            case e: AuthorisationException =>
              logger.info(s"Unauthorised because of '${e.reason}', ${e.toString}")
              Future.successful(Forbidden)
          }
