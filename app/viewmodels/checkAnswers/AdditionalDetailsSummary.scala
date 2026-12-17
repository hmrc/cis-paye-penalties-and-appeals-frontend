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

package viewmodels.checkAnswers

import controllers.pas.routes
import models.Service
import models.WhyYouAreAppealing.Contractor
import models.{CheckMode, UserAnswers}
import pages.pas.{AdditionalDetailsPage, WhyYouAreAppealingPage}
import play.api.i18n.Messages
import play.twirl.api.HtmlFormat
import uk.gov.hmrc.govukfrontend.views.Aliases.HtmlContent
import viewmodels.checkAnswers.summary.SummaryRowResult
import viewmodels.checkAnswers.summary.SummaryRowResult.{Missing, Row}
import viewmodels.govuk.summarylist.*
import viewmodels.implicits.*

object AdditionalDetailsSummary  {

  def row(service: Service, sid: Option[String], answers: UserAnswers)(implicit messages: Messages): Option[SummaryRowResult] = {
    val changeRoute = routes.AdditionalDetailsController.onPageLoad(service, sid, CheckMode)

    answers.get(AdditionalDetailsPage).map { answer =>
      Row(
        SummaryListRowViewModel(
          key     = "additionalDetails.checkYourAnswersLabel",
          value   = ValueViewModel(HtmlContent(HtmlFormat.escape(answer).toString)),
          actions = Seq(
            ActionItemViewModel("site.change", changeRoute.url)
              .withVisuallyHiddenText(messages("additionalDetails.change.hidden"))
          )
        )
      )
    }.orElse {
      answers.get(WhyYouAreAppealingPage) match {
        case Some(Contractor) if service == Service.Cis => None
        case Some(_) => Some(Missing(changeRoute))
        case _ => None
      }
    }
  }
}
