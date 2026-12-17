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

package controllers.splitter

import base.SpecBase
import config.FrontendAppConfig
import connectors.RateLimitedAllowListConnector
import controllers.actions.FakeSplitterAction
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.{never, reset, verify, when}
import org.scalatestplus.mockito.MockitoSugar
import play.api.test.FakeRequest
import play.api.test.Helpers.*

import scala.concurrent.{ExecutionContext, Future}

class SplitterControllerSpec extends SpecBase with MockitoSugar {

  implicit val ec: ExecutionContext = scala.concurrent.ExecutionContext.Implicits.global

  private val config    = mock[FrontendAppConfig]
  private val connector = mock[RateLimitedAllowListConnector]

  private def controller(identifier: Option[String] = Some("100/AB123")) =
    new SplitterController(
      stubMessagesControllerComponents(),
      config,
      connector,
      new FakeSplitterAction(identifier, stubControllerComponents().parsers)
    )

  private val entryPath = "cis/org/100/AB123/appeal"
  private val request   = FakeRequest(GET, s"/pas/$entryPath")

  private def setUp(useAllowList: Boolean, onList: Boolean = false): Unit = {
    reset(config, connector)
    when(config.useRateLimitedAllowList).thenReturn(useAllowList)
    when(config.splitterServiceName).thenReturn("service")
    when(config.splitterAllowListName).thenReturn("list")
    when(config.legacyPasUrl).thenReturn("/pas-legacy")
    when(connector.checkAllowList(any(), any(), any())(using any())).thenReturn(Future.successful(onList))
  }

  "SplitterController.landingPage" - {

    "must send a user on the allow list to the same path on this service" in {
      setUp(useAllowList = true, onList = true)

      val result = controller().landingPage(entryPath)(request)

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual "/cis/org/100/AB123/appeal"
      verify(connector).checkAllowList(eqTo("service"), eqTo("list"), eqTo("100/AB123"))(using any())
    }

    "must send a user who is not on the allow list to the same path on legacy" in {
      setUp(useAllowList = true, onList = false)

      val result = controller().landingPage(entryPath)(request)

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual "/pas-legacy/cis/org/100/AB123/appeal"
    }

    "must send everyone to legacy, without calling the allow list, when it is switched off" in {
      setUp(useAllowList = false)

      val result = controller().landingPage(entryPath)(request)

      redirectLocation(result).value mustEqual "/pas-legacy/cis/org/100/AB123/appeal"
      verify(connector, never()).checkAllowList(any(), any(), any())(using any())
    }

    "must send a user we can't identify to legacy, without calling the allow list" in {
      setUp(useAllowList = true, onList = true)

      val result = controller(identifier = None).landingPage(entryPath)(request)

      redirectLocation(result).value mustEqual "/pas-legacy/cis/org/100/AB123/appeal"
      verify(connector, never()).checkAllowList(any(), any(), any())(using any())
    }

    "must send a user to legacy when the allow list call fails" in {
      setUp(useAllowList = true)
      when(connector.checkAllowList(any(), any(), any())(using any())).thenReturn(Future.failed(new RuntimeException("boom")))

      val result = controller().landingPage(entryPath)(request)

      status(result) mustEqual SEE_OTHER
      redirectLocation(result).value mustEqual "/pas-legacy/cis/org/100/AB123/appeal"
    }

    "must keep the query string, on this service and on legacy" in {
      setUp(useAllowList = true, onList = true)
      val withQuery = FakeRequest(GET, s"/pas/$entryPath?a=1&b=2")

      redirectLocation(controller().landingPage(entryPath)(withQuery)).value mustEqual "/cis/org/100/AB123/appeal?a=1&b=2"

      setUp(useAllowList = true, onList = false)
      redirectLocation(controller().landingPage(entryPath)(withQuery)).value mustEqual "/pas-legacy/cis/org/100/AB123/appeal?a=1&b=2"
    }

    "must send the bare prefix on the allow list to the service start, and off the list to legacy" in {
      setUp(useAllowList = true, onList = true)
      redirectLocation(controller().landingPage("")(FakeRequest(GET, "/pas"))).value mustEqual "/cis-paye-penalties-and-appeals"

      setUp(useAllowList = true, onList = false)
      redirectLocation(controller().landingPage("")(FakeRequest(GET, "/pas"))).value mustEqual "/pas-legacy"
    }

    "must never redirect to another host, however the path starts" in {
      setUp(useAllowList = true, onList = true)

      val slashes = redirectLocation(controller().landingPage("//evil.example.com/x")(FakeRequest(GET, "/pas//evil.example.com/x"))).value
      slashes mustEqual "/evil.example.com/x"
      slashes must not startWith "//"

      val backslash = redirectLocation(controller().landingPage("/\\evil.example.com")(FakeRequest(GET, "/pas/"))).value
      backslash mustEqual "/evil.example.com"

      setUp(useAllowList = true, onList = false)
      redirectLocation(controller().landingPage("//evil.example.com")(FakeRequest(GET, "/pas//evil.example.com"))).value mustEqual "/pas-legacy/evil.example.com"
    }
  }
}
