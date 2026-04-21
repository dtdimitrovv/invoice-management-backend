package com.example.invoicemanagement.mapper;

import com.example.invoicemanagement.model.entity.Invoice;
import com.example.invoicemanagement.model.enumeration.CompanyType;
import com.example.invoicemanagement.model.http.request.InvoiceOperationRequest;
import com.example.invoicemanagement.model.http.response.InvoiceContentResponse;
import com.example.invoicemanagement.model.http.response.InvoiceResponse;
import com.example.invoicemanagement.repository.InvoiceRepository;
import com.example.invoicemanagement.service.company.CompanyService;
import com.example.invoicemanagement.util.NumberVerbalConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

public abstract class InvoiceMapperDecorator implements InvoiceMapper {
    private static final double DIVIDER_TO_EURO = 1.95583;

    @Autowired
    @Qualifier("delegate")
    private InvoiceMapper delegate;

    private InvoiceRepository invoiceRepository;

    private CompanyService companyService;

    @Override
    public Invoice map(InvoiceOperationRequest invoiceOperationRequest) {
        Invoice mapped = this.delegate.map(invoiceOperationRequest);
        mapped.setSerialNumber(this.invoiceRepository.findTopBySerialNumberNotNullOrderBySerialNumberDesc().orElseThrow().getSerialNumber() + 1);
        mapped.setProvider(this.companyService.findByType(CompanyType.SUPPLIER));
        mapped.setClient(this.companyService.findById(invoiceOperationRequest.getClientId()));

        return mapped;
    }

    @Override
    public InvoiceResponse map(Invoice invoice) {
        InvoiceResponse mapped = this.delegate.map(invoice);

        double totalPriceWithoutVatInEuro = mapped.getContents()
                .stream()
                .map(InvoiceContentResponse::totalPriceInBulgarianLev)
                .reduce(0D, Double::sum);
        mapped.setTotalPriceWithoutVatInEuro(totalPriceWithoutVatInEuro);

        double totalPriceWithVatInEuro =  Math.round(totalPriceWithoutVatInEuro * 1.2 * 100) / 100.0;
        mapped.setTotalPriceWithVatInEuro(totalPriceWithVatInEuro);

        mapped.setVatSumInEuro(totalPriceWithoutVatInEuro * 0.2);

        mapped.setVerbalTotalPriceWithVatInEuro(NumberVerbalConverter.toWords(totalPriceWithVatInEuro, NumberVerbalConverter.Currency.EUR));

        return mapped;
    }

    @Autowired
    public void setInvoiceRepository(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    @Autowired
    public void setCompanyService(CompanyService companyService) {
        this.companyService = companyService;
    }
}
