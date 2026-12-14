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

package it.controllers.internal

import play.api.libs.ws.WSResponse
import play.api.test.Helpers.*
import stubs.ObjectStoreStubs
import support.ComponentBaseISpec

class EvidenceDownloadControllerISpec
extends ComponentBaseISpec {

  private val fileReference = "test-reference"
  private val evidenceDownloadPath = s"/internal/amls/evidence/$fileReference"

  s"GET $evidenceDownloadPath" should {
    "return NotFound when no evidence file is found" in {
      givenAuthorisedWithStride()
      ObjectStoreStubs.givenObjectStoreGetObjectsSucceeds(fileReference, "")

      val result = getInternal(evidenceDownloadPath)

      result.status shouldBe NOT_FOUND
    }

    "return the evidence file and its metadata when a file is found" in {
      val fileName = "evidence.pdf"
      val fileContents = "evidence file contents"
      givenAuthorisedWithStride()
      ObjectStoreStubs.givenObjectStoreGetObjectsSucceeds(
        fileReference,
        s"""{"location":"/object-store/object/agent-services-account-frontend/$fileReference/$fileName","contentLength":${fileContents.length},"lastModified":"2026-01-01T00:00:00Z"}"""
      )
      ObjectStoreStubs.givenObjectStoreGetObjectSucceeds(
        fileReference,
        fileName,
        fileContents
      )

      val result = getInternal(evidenceDownloadPath)

      result.status shouldBe OK
      result.body shouldBe fileContents
      result.header("Content-Type") shouldBe Some("application/pdf")
      result.header("Content-Length") shouldBe Some(fileContents.length.toString)
      result.header("Content-MD5") shouldBe Some("test-md5")
      result.header("Last-Modified") shouldBe Some("Thu, 01 Jan 2026 00:00:00 GMT")
    }
  }

  private def getInternal(path: String): WSResponse =
    await(
      ws.url(s"http://localhost:$port$path")
        .withFollowRedirects(false)
        .withCookies(mockSessionCookie)
        .withHttpHeaders("Authorization" -> "Bearer mock-bearer-token")
        .get()
    )

}
