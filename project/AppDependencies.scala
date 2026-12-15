import sbt.*

object AppDependencies {

  private val playVersion: String = "play-30"
  private val bootstrapVersion: String = "10.10.0"
  private val mongoVersion: String = "2.15.0"

  val compile: Seq[ModuleID] = Seq(
    "uk.gov.hmrc"             %% s"bootstrap-frontend-$playVersion"            % bootstrapVersion,
    "uk.gov.hmrc.mongo"       %% s"hmrc-mongo-$playVersion"                    % mongoVersion,
    "uk.gov.hmrc"             %% s"play-frontend-hmrc-$playVersion"            % "13.19.0",
    "uk.gov.hmrc"             %% s"play-partials-$playVersion"                 % "10.2.0",
    "uk.gov.hmrc"             %% s"play-conditional-form-mapping-$playVersion" % "3.5.0",
    "uk.gov.hmrc"             %% s"crypto-json-$playVersion"                   % "8.4.0",
    "uk.gov.hmrc"             %% s"domain-$playVersion"                        % "13.0.0",
    "uk.gov.hmrc.objectstore" %% s"object-store-client-$playVersion"           % "2.6.0",
    "com.beachape"            %% "enumeratum-play"                             % "1.9.0",
    "org.apache.commons"       % "commons-text"                                % "1.15.0"
  )

  val test: Seq[ModuleID] = Seq(
    "uk.gov.hmrc"       %% s"bootstrap-test-$playVersion"  % bootstrapVersion,
    "uk.gov.hmrc.mongo" %% s"hmrc-mongo-test-$playVersion" % mongoVersion,
    "org.mockito"       %% "mockito-scala-scalatest"       % "2.2.1",
    "org.scalamock"     %% "scalamock"                     % "7.5.5"
  ).map(_ % Test)

}
