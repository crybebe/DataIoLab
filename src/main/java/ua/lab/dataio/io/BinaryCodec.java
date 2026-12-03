package ua.lab.dataio.io;

import ua.lab.dataio.model.Product;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Два бінарні підходи:
 *  1) стандартна серіалізація Java (ObjectOutputStream) — Serializable;
 *  2) власний компактний формат на DataOutputStream.
 */
public final class BinaryCodec {

    private BinaryCodec() { }

    // ---- 1. Java Serialization ----

    public static byte[] javaSerialize(Object o) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(o);
        }
        return bos.toByteArray();
    }

    @SuppressWarnings("unchecked")
    public static <T> T javaDeserialize(byte[] data) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(data))) {
            return (T) ois.readObject();
        }
    }

    // ---- 2. Власний бінарний формат ----

    public static byte[] customSerialize(List<Product> products) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(products.size() * 40 + 8);
        try (DataOutputStream out = new DataOutputStream(bos)) {
            out.writeInt(products.size());
            for (Product p : products) {
                out.writeInt(p.id());
                out.writeUTF(p.name());
                out.writeUTF(p.category());
                out.writeDouble(p.price());
                out.writeInt(p.quantity());
                out.writeLong(p.addedDate().toEpochDay());
            }
        }
        return bos.toByteArray();
    }

    public static List<Product> customDeserialize(byte[] data) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int n = in.readInt();
            List<Product> list = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                list.add(new Product(in.readInt(), in.readUTF(), in.readUTF(), in.readDouble(),
                        in.readInt(), LocalDate.ofEpochDay(in.readLong())));
            }
            return list;
        }
    }
}
