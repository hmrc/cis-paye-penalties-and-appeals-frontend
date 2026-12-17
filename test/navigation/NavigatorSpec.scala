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

package navigation

import base.SpecBase
import controllers.routes
import pages.pas.*
import models.*
import pages.Page

class NavigatorSpec extends SpecBase {

  val navigator = new Navigator

  "Navigator" - {

    "in Normal mode" - {

      "must go from a page that doesn't exist in the route map to Index" in {

        case object UnknownPage extends Page
        navigator.nextPage(Service.Cis, UnknownPage, NormalMode, UserAnswers("id")) mustBe routes.IndexController.onPageLoad(Service.Cis)
      }

      "must go from ExcuseEndDateKnownPage to ExcuseEndDateController" in {
        navigator.nextPage(Service.Cis, ExcuseEndDateKnownPage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.ExcuseEndDateController.onPageLoad(Service.Cis, NormalMode)
      }

      "must go from ExcuseEndDatePage to AdditionalDetailsController" in {
        navigator.nextPage(Service.Cis, ExcuseEndDatePage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.AdditionalDetailsController.onPageLoad(Service.Cis, NormalMode)
      }

      "must go from CisContractorEndDatePage to AdditionalDetailsController" in {
        navigator.nextPage(Service.Cis, CisContractorEndDatePage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.AdditionalDetailsController.onPageLoad(Service.Cis, NormalMode)
      }

      "must go from FileReturnDatePage to AdditionalDetailsController" in {
        navigator.nextPage(Service.Cis, FileReturnDatePage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.AdditionalDetailsController.onPageLoad(Service.Cis, NormalMode)
      }

      "must go from EmployingStopDatePage to AdditionalDetailsController" in {
        navigator.nextPage(Service.Paye, EmployingStopDatePage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.AdditionalDetailsController.onPageLoad(Service.Paye, NormalMode)
      }

      "must go from AdditionalDetailsPage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, AdditionalDetailsPage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis)
      }

      "must go from AdditionalDetailsPage to SendYourAppealController for PAYE" in {
        navigator.nextPage(Service.Paye, AdditionalDetailsPage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Paye)
      }
    }

    "in Check mode" - {

      "must go from a page that doesn't exist in the edit route map to CheckYourAnswers" in {

        case object UnknownPage extends Page
        navigator.nextPage(Service.Cis, UnknownPage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis)
      }

      "must go from ExcuseEndDatePage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, ExcuseEndDatePage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis)
      }

      "must go from CisContractorEndDatePage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, CisContractorEndDatePage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis)
      }

      "must go from FileReturnDatePage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, FileReturnDatePage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis)
      }

      "must go from EmployingStopDatePage to SendYourAppealController" in {
        navigator.nextPage(Service.Paye, EmployingStopDatePage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Paye)
      }

      "must go from AdditionalDetailsPage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, AdditionalDetailsPage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis)
      }

      "must go from AdditionalDetailsPage to SendYourAppealController for PAYE" in {
        navigator.nextPage(Service.Paye, AdditionalDetailsPage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Paye)
      }
    }
  }
}
