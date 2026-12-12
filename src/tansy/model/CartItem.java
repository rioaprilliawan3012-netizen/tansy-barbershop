package tansy.model;

/** Satu baris layanan di keranjang kasir sebelum disimpan. */
public class CartItem {

    public Service service;
    public Barber barber;

    public CartItem(Service service, Barber barber) {
        this.service = service;
        this.barber = barber;
    }
}
