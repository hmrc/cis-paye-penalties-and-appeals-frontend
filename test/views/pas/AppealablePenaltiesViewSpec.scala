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

package views.pas

import base.SpecBase
import models.{GetAppealablePenaltiesResponse, GetAppealablePenaltyItem, Service}
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.i18n.Messages
import play.api.test.FakeRequest
import viewmodels.appealablePenalties.AppealablePenaltiesViewModel
import views.html.pas.AppealablePenaltiesView

import java.time.LocalDate

class AppealablePenaltiesViewSpec extends SpecBase {

  private val application = applicationBuilder().build()
  private implicit val msgs: Messages = messages(application)
  private val view = application.injector.instanceOf[AppealablePenaltiesView]

  private def penalty(id: Int) = GetAppealablePenaltyItem(
    penaltyId        = id,
    issueDate        = LocalDate.of(2025, 1, 1),
    taxPeriodEndDate = LocalDate.of(2025, 4, 1),
    penaltyType      = "CIS3",
    penaltyAmount    = BigDecimal(100.00)
  )

  private def render(total: Int): Document = {
    val response = GetAppealablePenaltiesResponse(total, (1 to total).toList.map(penalty))
    val vm = AppealablePenaltiesViewModel.toViewModel(Service.Cis, None, response, 1, "/onward", true).value
    Jsoup.parse(view(Service.Cis, vm)(FakeRequest(), msgs).toString)
  }

  "AppealablePenaltiesView" - {

    "when there are penalties" - {

      "must wrap the table in a scrollable container" in {
        render(3).select("div.app-table-scroll > table.govuk-table").size mustBe 1
      }

      "must make the scroll container keyboard and screen-reader accessible" in {
        val wrapper = render(3).selectFirst("div.app-table-scroll")
        wrapper.attr("tabindex") mustBe "0"
        wrapper.attr("role") mustBe "region"
        wrapper.attr("aria-label") mustBe "Appealable penalties"
      }

      "must use small text on mobile" in {
        render(3).select("table.govuk-table--small-text-until-tablet").size mustBe 1
      }
    }

    "when there are no penalties" - {

      "must not render the table or the scroll container" in {
        val doc = render(0)
        doc.select("div.app-table-scroll").size mustBe 0
        doc.select("table").size mustBe 0
      }
    }
  }
}
