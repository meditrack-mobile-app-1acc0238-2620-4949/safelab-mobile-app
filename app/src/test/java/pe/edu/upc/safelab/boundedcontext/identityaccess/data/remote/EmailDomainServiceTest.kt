package pe.edu.upc.safelab.boundedcontext.identityaccess.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class EmailDomainServiceTest {
    @Test fun domainOnly() {
        assertEquals("gmail.com", EmailDomainService.domainOf("test@GMAIL.COM"))
        assertEquals(null, EmailDomainService.domainOf("invalid"))
    }
    @Test fun mxRecords() {
        assertEquals(EmailDomainService.Result.MAIL_EXCHANGE_FOUND, EmailDomainService.classifyMx(listOf("10 mail.example.com.")))
        assertEquals(EmailDomainService.Result.NULL_MX, EmailDomainService.classifyMx(listOf("0 .")))
        assertEquals(EmailDomainService.Result.NO_MX_FOUND, EmailDomainService.classifyMx(emptyList()))
    }
}
