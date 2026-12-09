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

package it.controllers.amls

import play.api.libs.json.Json
import play.api.test.Helpers.*
import stubs.ObjectStoreStubs
import support.ComponentBaseISpec

class EvidenceDownloadControllerISpec
extends ComponentBaseISpec {

  private val fileReference = "test-reference"
  private val evidenceDownloadPath = s"/amls/evidence-download-url/$fileReference"

  s"GET $evidenceDownloadPath" should {
    "return NoContent when no evidence file is found" in {
      givenAuthorisedWithStride()
      ObjectStoreStubs.givenObjectStoreGetObjectsSucceeds(fileReference, "")

      val result = get(evidenceDownloadPath)

      result.status shouldBe NO_CONTENT
    }

    "return the presigned download URL when an evidence file is found" in {
      val downloadUrl = "https://downloads.example/evidence.pdf?token=test-token"
      givenAuthorisedWithStride()
      ObjectStoreStubs.givenObjectStoreGetObjectsSucceeds(fileReference, """{"location":"/object-store/object/agent-services-account-frontend/test-reference/evidence.pdf","contentLength":1234,"lastModified":"2026-01-01T00:00:00Z"}""")
      ObjectStoreStubs.givenPresignedUrlSucceeds(downloadUrl)

      val result = get(evidenceDownloadPath)

      result.status shouldBe OK
      Json.parse(result.body) shouldBe Json.obj("downloadUrl" -> downloadUrl)
    }
  }
}
