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

package uk.gov.hmrc.agentservicesaccount.services

import org.apache.pekko.NotUsed
import org.apache.pekko.stream.scaladsl.Source
import org.apache.pekko.util.ByteString
import org.mockito.ArgumentMatchersSugar
import org.mockito.IdiomaticMockito
import org.scalatest.concurrent.ScalaFutures.convertScalaFuture
import org.scalatestplus.play.PlaySpec
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import uk.gov.hmrc.agentservicesaccount.config.AppConfig
import uk.gov.hmrc.agentservicesaccount.models.upscan.FileUploadReference
import uk.gov.hmrc.agentservicesaccount.models.upscan.UpscanSuccess
import uk.gov.hmrc.agentservicesaccount.utils.RequestSupport.hc
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.objectstore.client.Md5Hash
import uk.gov.hmrc.objectstore.client.ObjectListing
import uk.gov.hmrc.objectstore.client.ObjectMetadata
import uk.gov.hmrc.objectstore.client.ObjectSummary
import uk.gov.hmrc.objectstore.client.ObjectSummaryWithMd5
import uk.gov.hmrc.objectstore.client.Path
import uk.gov.hmrc.objectstore.client.RetentionPeriod
import uk.gov.hmrc.objectstore.client.Sha256Checksum
import uk.gov.hmrc.objectstore.client.http.ObjectStoreContentRead
import uk.gov.hmrc.objectstore.client.play.PlayObjectStoreClient
import uk.gov.hmrc.objectstore.client.play.ResBody

import java.net.URL
import java.time.Instant
import scala.concurrent.ExecutionContext
import scala.concurrent.Future

class ObjectStoreServiceSpec
extends PlaySpec
with IdiomaticMockito
with ArgumentMatchersSugar {

  implicit val ec: ExecutionContext = ExecutionContext.global
  implicit val request: FakeRequest[AnyContentAsEmpty.type] = FakeRequest()

  private val owner = "agent-services-account-frontend"
  private val timestamp = Instant.parse("2026-01-01T00:00:00Z")
  private val fileReference = "evidence-reference"

  trait Setup {

    val objectStoreClient: PlayObjectStoreClient = mock[PlayObjectStoreClient]
    val appConfig: AppConfig = mock[AppConfig]
    appConfig.objectStoreOwner returns owner

    val service = new ObjectStoreService(objectStoreClient, appConfig)

  }

  "transferFileToObjectStore" should {
    "upload the evidence file with its metadata and return the stored path" in new Setup {
      val downloadUrl = "https://upscan.example/evidence.pdf"
      val checksum = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
      val targetPath = Path.File(Path.Directory(s"/$fileReference"), "evidence.pdf")
      val storedPath = Path.File(Path.Directory(s"$owner/$fileReference"), "evidence.pdf")
      val upload = UpscanSuccess(
        reference = FileUploadReference(fileReference),
        timestamp = timestamp,
        downloadUrl = downloadUrl,
        fileName = "evidence.pdf",
        mimeType = "application/pdf",
        checksum = checksum,
        sizeInBytes = 1234L
      )

      objectStoreClient.uploadFromUrl(
        new URL(downloadUrl),
        targetPath,
        RetentionPeriod.SixMonths,
        Some("application/pdf"),
        None,
        Some(Sha256Checksum.fromHex(checksum)),
        owner
      )(*[HeaderCarrier]) returns Future.successful(
        ObjectSummaryWithMd5(
          storedPath,
          1234L,
          Md5Hash("hash"),
          timestamp
        )
      )

      service.transferFileToObjectStore(upload).futureValue mustBe storedPath
    }
  }

  "getEvidenceFile" should {
    "return None when no evidence file is found" in new Setup {
      objectStoreClient.listObjects(Path.Directory(fileReference), owner)(*[HeaderCarrier]) returns
        Future.successful(ObjectListing(Nil))

      service.getEvidenceFile(fileReference).futureValue mustBe None
    }

    "return the first evidence file and request it from the evidence directory" in new Setup {
      val fileName = "evidence.pdf"
      val expectedPath = Path.File(Path.Directory(fileReference), fileName)
      val storedPath = Path.File(Path.Directory(s"$owner/$fileReference"), fileName)
      val contentBytes = ByteString("evidence file contents")
      val content = Source.single(contentBytes)
      val evidenceFile = uk.gov.hmrc.objectstore.client.Object(
        storedPath,
        content,
        ObjectMetadata(
          contentType = "application/pdf",
          contentLength = contentBytes.length.toLong,
          contentMd5 = Md5Hash("hash"),
          lastModified = timestamp,
          userMetadata = Map.empty
        )
      )

      objectStoreClient.listObjects(Path.Directory(fileReference), owner)(*[HeaderCarrier]) returns Future.successful(
        ObjectListing(List(
          ObjectSummary(
            storedPath,
            contentBytes.length.toLong,
            timestamp
          ),
          ObjectSummary(
            Path.File(Path.Directory(s"$owner/$fileReference"), "supporting-document.pdf"),
            100L,
            timestamp
          )
        ))
      )
      objectStoreClient.getObject(expectedPath, owner)(
        *[ObjectStoreContentRead[
          Future,
          ResBody,
          Source[ByteString, NotUsed]
        ]],
        *[HeaderCarrier]
      ) returns Future.successful(Some(evidenceFile))

      service.getEvidenceFile(fileReference).futureValue mustBe Some(evidenceFile)
    }
  }

  "deleteObject" should {
    "delete every object in the evidence directory" in new Setup {
      val firstObject = Path.File(Path.Directory(s"$owner/$fileReference"), "evidence.pdf")
      val secondObject = Path.File(Path.Directory(s"$owner/$fileReference"), "supporting-document.pdf")

      objectStoreClient.listObjects(Path.Directory(s"/$fileReference"), owner)(*[HeaderCarrier]) returns Future.successful(
        ObjectListing(
          List(
            ObjectSummary(
              firstObject,
              1234L,
              timestamp
            ),
            ObjectSummary(
              secondObject,
              5678L,
              timestamp
            )
          )
        )
      )
      objectStoreClient.deleteObject(Path.File(Path.Directory(s"/$fileReference"), "evidence.pdf"), owner)(*[HeaderCarrier]) returns Future.successful(())
      objectStoreClient.deleteObject(Path.File(Path.Directory(s"/$fileReference"), "supporting-document.pdf"), owner)(*[HeaderCarrier]) returns
        Future.successful(())

      service.deleteObject(fileReference).futureValue mustBe (())
      objectStoreClient.deleteObject(Path.File(Path.Directory(s"/$fileReference"), "evidence.pdf"), owner)(*[HeaderCarrier]) wasCalled once
      objectStoreClient.deleteObject(Path.File(Path.Directory(s"/$fileReference"), "supporting-document.pdf"), owner)(*[HeaderCarrier]) wasCalled once
    }

    "complete without failing when listing the evidence directory fails" in new Setup {
      objectStoreClient.listObjects(Path.Directory(s"/$fileReference"), owner)(*[HeaderCarrier]) returns
        Future.failed(new RuntimeException("Object Store unavailable"))

      service.deleteObject(fileReference).futureValue mustBe (())
    }
  }

}
