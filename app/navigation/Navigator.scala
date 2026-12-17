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

import javax.inject.{Inject, Singleton}
import play.api.mvc.Call
import pages.*
import models.*
import pages.pas.*

@Singleton
class Navigator @Inject()() {

  private def normalRoutes(service: Service): Page => UserAnswers => Call = {
    case ExcuseEndDateKnownPage =>
      _ => controllers.pas.routes.ExcuseEndDateController.onPageLoad(service, NormalMode)
    case ExcuseEndDatePage =>
      _ => controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, NormalMode)
    case CisContractorEndDatePage =>
      _ => controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, NormalMode)
    case FileReturnDatePage =>
      _ => controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, NormalMode)
    case EmployingStopDatePage =>
      _ => controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, NormalMode)
    case AdditionalDetailsPage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service)
    case _ => _ => controllers.routes.IndexController.onPageLoad(service)
  }

  private def checkRouteMap(service: Service): Page => UserAnswers => Call = {
    case ExcuseEndDatePage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service)
    case CisContractorEndDatePage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service)
    case FileReturnDatePage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service)
    case EmployingStopDatePage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service)
    case AdditionalDetailsPage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service)
    case _ => _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service)
  }

  def nextPage(service: Service, page: Page, mode: Mode, userAnswers: UserAnswers): Call = mode match {
    case NormalMode =>
      normalRoutes(service)(page)(userAnswers)
    case CheckMode =>
      checkRouteMap(service)(page)(userAnswers)
  }
}
