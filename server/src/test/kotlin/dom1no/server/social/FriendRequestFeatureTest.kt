package dom1no.server.social

import io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME
import org.junit.platform.suite.api.ConfigurationParameter
import org.junit.platform.suite.api.IncludeEngines
import org.junit.platform.suite.api.SelectClasspathResource
import org.junit.platform.suite.api.Suite

@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("DUC-02-send-friend-request.feature")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "dom1no.server.social")
class FriendRequestFeatureTest
