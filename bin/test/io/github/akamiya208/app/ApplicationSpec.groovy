package io.github.akamiya208.app

import org.springframework.boot.test.context.SpringBootTest
import spock.lang.Specification

@SpringBootTest
class ApplicationSpec extends Specification {

	def "contextLoads"() {
		expect:
		true
	}
}
