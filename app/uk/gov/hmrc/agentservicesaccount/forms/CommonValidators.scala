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

package uk.gov.hmrc.agentservicesaccount.forms

import play.api.data.Forms.boolean
import play.api.data.Forms.optional
import play.api.data.Forms.text
import play.api.data.Mapping
import play.api.data.validation._

import scala.annotation.tailrec

object CommonValidators {

  val PAYE_EMAIL_MAX_LENGTH = 129
  val STT_EMAIL_MAX_LENGTH = 132
  val CT_SA_EMAIL_MAX_LENGTH = 50

  val trimmedText: Mapping[String] = text.transform[String](x => x.trim, x => x)
  val textWithoutWhitespace: Mapping[String] = text.transform[String](x => x.replaceAll(" ", ""), x => x)
  val trimmedAndNormalisedText: Mapping[String] = text.transform[String](x => x.trim.replaceAll("[‘’]", "'"), x => x)

  def useAsaDataMapping(errorKey: String): Mapping[Boolean] = optional(boolean)
    .verifying(errorKey, _.isDefined)
    .transform(_.get, Some(_))

  def checkOneAtATime[A](constraints: Seq[Constraint[A]]): Constraint[A] = Constraint[A] {
    (fieldValue: A) =>
      @tailrec
      def loop(c: List[Constraint[A]]): ValidationResult =
        c match {
          case Nil => Valid
          case head :: tail =>
            head(fieldValue) match {
              case i @ Invalid(_) => i
              case Valid => loop(tail)
            }
        }

      loop(constraints.toList)
  }

}
