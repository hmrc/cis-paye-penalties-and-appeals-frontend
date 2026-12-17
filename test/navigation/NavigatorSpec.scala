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
        navigator.nextPage(Service.Cis, None, UnknownPage, NormalMode, UserAnswers("id")) mustBe routes.IndexController.onPageLoad(Service.Cis)
      }

      "must go from ExcuseEndDateKnownPage to ExcuseEndDateController" in {
        navigator.nextPage(Service.Cis, None, ExcuseEndDateKnownPage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.ExcuseEndDateController.onPageLoad(Service.Cis, None, NormalMode)
      }

      "must go from ExcuseEndDatePage to AdditionalDetailsController" in {
        navigator.nextPage(Service.Cis, None, ExcuseEndDatePage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.AdditionalDetailsController.onPageLoad(Service.Cis, None, NormalMode)
      }

      "must go from CisContractorEndDatePage to AdditionalDetailsController" in {
        navigator.nextPage(Service.Cis, None, CisContractorEndDatePage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.AdditionalDetailsController.onPageLoad(Service.Cis, None, NormalMode)
      }

      "must go from FileReturnDatePage to AdditionalDetailsController" in {
        navigator.nextPage(Service.Cis, None, FileReturnDatePage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.AdditionalDetailsController.onPageLoad(Service.Cis, None, NormalMode)
      }

      "must go from EmployingStopDatePage to AdditionalDetailsController" in {
        navigator.nextPage(Service.Paye, None, EmployingStopDatePage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.AdditionalDetailsController.onPageLoad(Service.Paye, None, NormalMode)
      }

      "must go from AdditionalDetailsPage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, None, AdditionalDetailsPage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None)
      }

      "must go from AdditionalDetailsPage to SendYourAppealController for PAYE" in {
        navigator.nextPage(Service.Paye, None, AdditionalDetailsPage, NormalMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Paye, None)
      }
    }

    "in Check mode" - {

      "must go from a page that doesn't exist in the edit route map to CheckYourAnswers" in {

        case object UnknownPage extends Page
        navigator.nextPage(Service.Cis, None, UnknownPage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None)
      }

      "must go from ExcuseEndDatePage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, None, ExcuseEndDatePage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None)
      }

      "must go from CisContractorEndDatePage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, None, CisContractorEndDatePage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None)
      }

      "must go from FileReturnDatePage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, None, FileReturnDatePage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None)
      }

      "must go from EmployingStopDatePage to SendYourAppealController" in {
        navigator.nextPage(Service.Paye, None, EmployingStopDatePage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Paye, None)
      }

      "must go from AdditionalDetailsPage to SendYourAppealController" in {
        navigator.nextPage(Service.Cis, None, AdditionalDetailsPage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Cis, None)
      }

      "must go from AdditionalDetailsPage to SendYourAppealController for PAYE" in {
        navigator.nextPage(Service.Paye, None, AdditionalDetailsPage, CheckMode, UserAnswers("id")) mustBe controllers.pas.routes.SendYourAppealController.onPageLoad(Service.Paye, None)
      }
    }
  }
}
