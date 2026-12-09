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

package stubs

import com.github.tomakehurst.wiremock.client.WireMock.*
import com.github.tomakehurst.wiremock.stubbing.StubMapping
import play.api.test.Helpers.OK

object ObjectStoreStubs {

  def givenObjectStoreUploadFromUrlSucceeds(): StubMapping = {
    stubFor(
      post(urlEqualTo("/object-store/ops/upload-from-url"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(
              """
                |{
                |  "location": "agent-services-account-frontend/test-ref",
                |  "contentLength": 12345,
                |  "contentMD5": "a3c2f1e38701bd2c7b54ebd7b1cd0dbc",
                |  "lastModified": "2024-01-01T12:00:00Z"
                |}
              """.stripMargin
            )
        )
    )
  }

  def givenObjectStoreGetObjectsSucceeds(
    downloadUrl: String,
    objectSummaries: String
  ): StubMapping = {
    stubFor(
      get(urlMatching(s"/object-store/list/agent-services-account-frontend/$downloadUrl"))
        .willReturn(
          aResponse()
            .withStatus(OK)
            .withHeader("Content-Type", "application/json")
            .withBody(s"""{"objectSummaries": [$objectSummaries]}""")
        )
    )
  }

  def givenObjectStoreGetObjectSucceeds(
    fileReference: String,
    fileName: String,
    fileContents: String
  ): StubMapping =
    stubFor(
      get(urlEqualTo(s"/object-store/object/agent-services-account-frontend/$fileReference/$fileName"))
        .willReturn(
          aResponse()
            .withStatus(OK)
            .withHeader("Content-Type", "application/pdf")
            .withHeader("Content-Length", fileContents.length.toString)
            .withHeader("Content-MD5", "test-md5")
            .withHeader("Last-Modified", "Thu, 01 Jan 2026 00:00:00 GMT")
            .withBody(fileContents)
        )
    )

  def givenPresignedUrlSucceeds(downloadUrl: String): StubMapping = {
    stubFor(
      post(urlEqualTo("/object-store/ops/presigned-url"))
        .willReturn(
          aResponse()
            .withStatus(OK)
            .withHeader("Content-Type", "application/json")
            .withBody(s"""{"downloadUrl":"$downloadUrl","contentLength":1234,"contentMD5":"test-md5"}""")
        )
    )
  }

}
