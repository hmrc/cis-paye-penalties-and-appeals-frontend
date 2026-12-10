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

package models

import play.api.mvc.PathBindable

/** The two services that share this frontend. The root of the URL decides which one a request is for. */
enum Service(val root: String):
  case Cis  extends Service("appeal-a-cis-penalty")
  case Paye extends Service("appeal-a-paye-penalty")

object Service:

  def fromRoot(root: String): Option[Service] = values.find(_.root == root)

  given PathBindable[Service] = new PathBindable[Service]:
    override def bind(key: String, value: String): Either[String, Service] =
      fromRoot(value).toRight(s"Unknown service: $value")

    override def unbind(key: String, value: Service): String = value.root
