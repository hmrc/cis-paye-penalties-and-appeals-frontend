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

package models.requests

import models.EmployerReference
import play.api.mvc.{Request, WrappedRequest}

/** For an agent, `sessionId` is the id from the url that points at their own record. Everyone else has none and keeps
  * one record per user, so `answersKey` is the key the answers are stored under in both cases.
  */
case class IdentifierRequest[A] (
                                  request: Request[A],
                                  userId: String,
                                  employerReference: EmployerReference,
                                  isAgent: Boolean = false,
                                  sessionId: Option[String] = None
                                ) extends WrappedRequest[A](request) {

  def answersKey: String = sessionId.getOrElse(userId)
}
