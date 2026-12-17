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

  private def normalRoutes(service: Service, sid: Option[String]): Page => UserAnswers => Call = {
    case ExcuseEndDateKnownPage =>
      _ => controllers.pas.routes.ExcuseEndDateController.onPageLoad(service, sid, NormalMode)
    case ExcuseEndDatePage =>
      _ => controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, sid, NormalMode)
    case CisContractorEndDatePage =>
      _ => controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, sid, NormalMode)
    case FileReturnDatePage =>
      _ => controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, sid, NormalMode)
    case EmployingStopDatePage =>
      _ => controllers.pas.routes.AdditionalDetailsController.onPageLoad(service, sid, NormalMode)
    case AdditionalDetailsPage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service, sid)
    case _ => _ => controllers.routes.IndexController.onPageLoad(service)
  }

  private def checkRouteMap(service: Service, sid: Option[String]): Page => UserAnswers => Call = {
    case ExcuseEndDatePage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service, sid)
    case CisContractorEndDatePage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service, sid)
    case FileReturnDatePage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service, sid)
    case EmployingStopDatePage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service, sid)
    case AdditionalDetailsPage =>
      _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service, sid)
    case _ => _ => controllers.pas.routes.SendYourAppealController.onPageLoad(service, sid)
  }

  def nextPage(service: Service, sid: Option[String], page: Page, mode: Mode, userAnswers: UserAnswers): Call = mode match {
    case NormalMode =>
      normalRoutes(service, sid)(page)(userAnswers)
    case CheckMode =>
      checkRouteMap(service, sid)(page)(userAnswers)
  }
}
