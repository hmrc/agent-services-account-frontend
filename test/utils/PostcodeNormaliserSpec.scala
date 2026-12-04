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

package utils

import support.UnitSpec
import uk.gov.hmrc.agentservicesaccount.utils.PostcodeNormaliser

class PostcodeNormaliserSpec
extends UnitSpec {

  "Parsing a postcode" can {
    "normalise valid but non-standard postcodes" in {
      // missing space
      PostcodeNormaliser.normalise("G11XQ") shouldBe "G1 1XQ"
      PostcodeNormaliser.normalise("W127FW") shouldBe "W12 7FW"
      PostcodeNormaliser.normalise("SW1A2AA") shouldBe "SW1A 2AA"
      PostcodeNormaliser.normalise("TF43TR") shouldBe "TF4 3TR"
      PostcodeNormaliser.normalise("W1A0AX") shouldBe "W1A 0AX"
      // extra spaces
      PostcodeNormaliser.normalise("G1  1XQ") shouldBe "G1 1XQ"
      PostcodeNormaliser.normalise("W12  7FW") shouldBe "W12 7FW"
      PostcodeNormaliser.normalise("SW1A  2AA") shouldBe "SW1A 2AA"
    }

    "uppercase valid but non-standard postcodes" in {
      PostcodeNormaliser.normalise("g1 1xq") shouldBe "G1 1XQ"
      PostcodeNormaliser.normalise("w12 7fw") shouldBe "W12 7FW"
      PostcodeNormaliser.normalise("sw1a 2aa") shouldBe "SW1A 2AA"
      PostcodeNormaliser.normalise("tf4 3tr") shouldBe "TF4 3TR"
      PostcodeNormaliser.normalise("Tf43tR") shouldBe "TF4 3TR"
      PostcodeNormaliser.normalise("w1a 0ax") shouldBe "W1A 0AX"
    }
  }

}
