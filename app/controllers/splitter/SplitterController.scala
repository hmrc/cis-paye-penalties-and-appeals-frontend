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

import config.FrontendAppConfig
import connectors.RateLimitedAllowListConnector
import controllers.actions.OptionalIdentifierAction
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Result}
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import uk.gov.hmrc.play.http.HeaderCarrierConverter

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

/** Sits on the old public url of the legacy service. A user on the allow list goes to the same path on this service, anyone
  * else (not signed in, not identified, not on the list, allow list switched off) goes to the same path on the legacy service.
  * Remove with the rest of the splitter after private beta.
  */
@Singleton
class SplitterController @Inject()(
                                    val controllerComponents: MessagesControllerComponents,
                                    val config: FrontendAppConfig,
                                    val rateLimitedAllowListConnector: RateLimitedAllowListConnector,
                                    identify: OptionalIdentifierAction
                                  )(implicit ec: ExecutionContext)
  extends FrontendBaseController with SplitterAllowList {

  def landingPage(path: String): Action[AnyContent] = identify.async { implicit request =>
    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)

    // The path comes from the url, so take off leading slashes (and backslashes, which a browser reads as slashes). That
    // keeps every redirect on this host, whatever is typed after the prefix.
    val cleanPath = path.dropWhile(c => c == '/' || c == '\\')
    val query     = if (request.rawQueryString.isEmpty) "" else s"?${request.rawQueryString}"

    def toLegacy: Result = {
      val base = if (cleanPath.isEmpty) config.legacyPasUrl else s"${config.legacyPasUrl}/$cleanPath"
      Redirect(base + query)
    }

    def toNewService: Result = {
      val base = if (cleanPath.isEmpty) controllers.routes.IndexController.redirectToCis().url else s"/$cleanPath"
      Redirect(base + query)
    }

    if (request.identifier.isEmpty) {
      logger.info("[SplitterController][landingPage] No identifier for the user, sending them to legacy")
      Future.successful(toLegacy)
    } else {
      checkAllowList(request).map {
        case true  => toNewService
        case false => toLegacy
      }
    }
  }
}
