package ir.riskstrategy.security;

import ir.riskstrategy.common.error.ApiErrorWriter;
import ir.riskstrategy.common.error.ErrorCode;
import ir.riskstrategy.config.IranRiskProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class OriginCsrfFilter extends OncePerRequestFilter {

    private final IranRiskProperties properties;
    private final ApiErrorWriter errorWriter;

    public OriginCsrfFilter(IranRiskProperties properties, ApiErrorWriter errorWriter) {
        this.properties = properties;
        this.errorWriter = errorWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!HttpMethod.POST.matches(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return !path.equals("/api/admin/v1/auth/refresh") && !path.equals("/api/admin/v1/auth/logout");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(properties.getSecurity().getCsrfHeader());
        String origin = request.getHeader("Origin");
        boolean headerMatches = properties.getSecurity().getCsrfHeaderValue().equals(header);
        boolean originAllowed = origin != null && properties.getSecurity().getCors().originList().contains(origin);
        if (!headerMatches || !originAllowed) {
            errorWriter.write(request, response, HttpStatus.FORBIDDEN, ErrorCode.CSRF_REJECTED, "Refresh request was rejected.");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
