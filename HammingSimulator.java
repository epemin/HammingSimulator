import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

public class HammingSimulator extends JFrame {

    // Arayüz Elemanları
    private JComboBox<String> comboMode;
    private JTextField txtDataIn;
    private JPanel panelScrollContainer;
    private JLabel lblSyndrome;
    private JLabel lblErrorSignal;
    private JLabel lblDataOut;

    // Bellekte saklanan bitlerin mevcut durumu (0 veya 1)
    private ArrayList<Integer> memoryBits = new ArrayList<>();

    public HammingSimulator() {
        // Pencere Ayarları
        setTitle("BLM230 Bilgisayar Mimarisi - Hamming Code Simülatörü");
        setSize(950, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // ==========================================
        // 1. ÜST PANEL: Giriş ve Kontrol Paneli (Data In)
        // ==========================================
        JPanel panelTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        panelTop.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), " Giriş ve Kontrol Paneli (Data In) ",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Arial", Font.BOLD, 12)));

        panelTop.add(new JLabel("Veri Uzunluğu Seçin:"));
        comboMode = new JComboBox<>(new String[]{"8-Bit", "16-Bit", "32-Bit"});
        panelTop.add(comboMode);

        panelTop.add(new JLabel("Veri Girişi (Binary):"));
        txtDataIn = new JTextField("10110010", 25);
        txtDataIn.setFont(new Font("Monospaced", Font.BOLD, 13));
        panelTop.add(txtDataIn);

        JButton btnWrite = new JButton("Belleğe Yaz (f fonksiyonu)");
        btnWrite.setBackground(new Color(76, 175, 80));
        btnWrite.setForeground(Color.WHITE);
        btnWrite.setFont(new Font("Arial", Font.BOLD, 11));
        panelTop.add(btnWrite);

        add(panelTop, BorderLayout.NORTH);

        // ==========================================
        // 2. ORTA PANEL: Bellek Hücreleri Matrisi (Memory)
        // ==========================================
        JPanel panelMid = new JPanel(new BorderLayout());
        panelMid.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), " Bellek Matrisi (Yapay hata enjekte etmek için bitlere tıklayın) ",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Arial", Font.BOLD, 12)));

        panelScrollContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 15));
        panelScrollContainer.setBackground(Color.WHITE);

        JScrollPane scrollPane = new JScrollPane(panelScrollContainer);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        panelMid.add(scrollPane, BorderLayout.CENTER);

        add(panelMid, BorderLayout.CENTER);

        // ==========================================
        // 3. ALT PANEL: Karşılaştırıcı ve Düzeltici (Compare & Corrector)
        // ==========================================
        JPanel panelBottom = new JPanel(new GridLayout(4, 1, 5, 5));
        panelBottom.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), " Karşılaştırıcı ve Düzeltici Çıktıları ",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("Arial", Font.BOLD, 12)));

        JButton btnCheck = new JButton("Bellekten Oku ve Kontrol Et");
        btnCheck.setBackground(new Color(33, 150, 243));
        btnCheck.setForeground(Color.WHITE);
        btnCheck.setFont(new Font("Arial", Font.BOLD, 13));
        panelBottom.add(btnCheck);

        lblSyndrome = new JLabel("Sendrom Kelimesi: --");
        lblSyndrome.setFont(new Font("Monospaced", Font.BOLD, 12));
        panelBottom.add(lblSyndrome);

        lblErrorSignal = new JLabel("Error Signal: --");
        lblErrorSignal.setFont(new Font("Arial", Font.BOLD, 12));
        lblErrorSignal.setForeground(Color.GRAY);
        panelBottom.add(lblErrorSignal);

        lblDataOut = new JLabel("Data Out (Çıktı): --", SwingConstants.CENTER);
        lblDataOut.setFont(new Font("Monospaced", Font.BOLD, 15));
        lblDataOut.setForeground(Color.BLACK);
        panelBottom.add(lblDataOut);

        add(panelBottom, BorderLayout.SOUTH);

        // ==========================================
        // Olay Dinleyicileri (Event Listeners)
        // ==========================================

        // Mod Değiştiğinde Giriş Alanını Düzenle
        comboMode.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String mode = (String) comboMode.getSelectedItem();
                if ("8-Bit".equals(mode)) {
                    txtDataIn.setText("10110010");
                } else if ("16-Bit".equals(mode)) {
                    txtDataIn.setText("1101001010110001");
                } else if ("32-Bit".equals(mode)) {
                    txtDataIn.setText("11010010101100011011110011000011");
                }
                memoryBits.clear();
                panelScrollContainer.removeAll();
                panelScrollContainer.revalidate();
                panelScrollContainer.repaint();
                clearResults();
            }
        });

        // Belleğe Yazma Tetikleyicisi
        btnWrite.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleWriteToMemory();
            }
        });

        // Kontrol Etme Tetikleyicisi
        btnCheck.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleReadAndCheck();
            }
        });
    }

    // ==========================================
    // HAMMING CODE HESAPLAMA VE AYRIŞTIRMA MANTIĞI
    // ==========================================

    private int getRequiredParityBits(int m) {
        if (m == 8) return 4;
        if (m == 16) return 5;
        if (m == 32) return 6;
        return 0;
    }

    private boolean isPowerOfTwo(int n) {
        return n > 0 && (n & (n - 1)) == 0;
    }

    private void handleWriteToMemory() {
        String mode = (String) comboMode.getSelectedItem();
        int m = mode.equals("8-Bit") ? 8 : (mode.equals("16-Bit") ? 16 : 32);
        String inputStr = txtDataIn.getText().trim();

        // Giriş Doğrulama
        if (inputStr.length() != m || !inputStr.matches("[01]+")) {
            JOptionPane.showMessageDialog(this, "Lütfen seçilen mod için tam olarak " + m + " bitlik '0' veya '1' içeren değer girin.", "Giriş Hatası", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int k = getRequiredParityBits(m);
        int totalBits = m + k;

        // 1 Tabanlı dizilim mantığı için geçici dizi
        int[] hammingCode = new int[totalBits + 1];

        // Veri bitlerini parite olmayan konumlara yerleştir
        int dataIdx = 0;
        for (int i = 1; i <= totalBits; i++) {
            if (!isPowerOfTwo(i)) {
                hammingCode[i] = Character.getNumericValue(inputStr.charAt(dataIdx));
                dataIdx++;
            }
        }

        // Parite bitlerini hesapla (Even Parity)
        for (int p = 0; p < k; p++) {
            int parityPos = 1 << p;
            int xorSum = 0;
            for (int i = 1; i <= totalBits; i++) {
                if (i != parityPos && (i & parityPos) != 0) {
                    xorSum ^= hammingCode[i];
                }
            }
            hammingCode[parityPos] = xorSum;
        }

        // Listeyi Güncelle
        memoryBits.clear();
        for (int i = 1; i <= totalBits; i++) {
            memoryBits.add(hammingCode[i]);
        }

        refreshMemoryUI();
        clearResults();
    }

    private void refreshMemoryUI() {
        panelScrollContainer.removeAll();

        for (int i = 0; i < memoryBits.size(); i++) {
            int bitPos = i + 1;
            int bitVal = memoryBits.get(i);
            String btnText;
            Color btnColor;

            if (isPowerOfTwo(bitPos)) {
                btnColor = new Color(187, 222, 251); // Parite bitleri soft mavi
                btnText = "P" + bitPos + "\n[" + bitVal + "]";
            } else {
                btnColor = new Color(200, 230, 201); // Veri bitleri soft yeşil
                btnText = "D" + bitPos + "\n[" + bitVal + "]";
            }

            // Çok satırlı buton metni desteği için HTML kullanıyoruz
            JButton btnBit = new JButton("<html><center>" + btnText.replaceAll("\n", "<br>") + "</center></html>");
            btnBit.setBackground(btnColor);
            btnBit.setFont(new Font("Monospaced", Font.BOLD, 11));
            btnBit.setPreferredSize(new Dimension(65, 55));
            btnBit.setFocusable(false);

            // Yapay Hata Enjeksiyonu Olayı
            final int index = i;
            btnBit.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    int currentVal = memoryBits.get(index);
                    memoryBits.set(index, currentVal == 0 ? 1 : 0);
                    refreshMemoryUI();
                }
            });

            panelScrollContainer.add(btnBit);
        }

        panelScrollContainer.revalidate();
        panelScrollContainer.repaint();
    }

    private void handleReadAndCheck() {
        if (memoryBits.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Bellekte veri bulunamadı! Önce 'Belleğe Yaz' butonuna basın.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String mode = (String) comboMode.getSelectedItem();
        int m = mode.equals("8-Bit") ? 8 : (mode.equals("16-Bit") ? 16 : 32);
        int k = getRequiredParityBits(m);
        int totalBits = m + k;

        // 1 tabanlı diziye kopyala
        int[] h = new int[totalBits + 1];
        for (int i = 0; i < memoryBits.size(); i++) {
            h[i + 1] = memoryBits.get(i);
        }

        // Sendrom Hesaplama
        int syndrome = 0;
        for (int p = 0; p < k; p++) {
            int parityPos = 1 << p;
            int xorSum = 0;
            for (int i = 1; i <= totalBits; i++) {
                if ((i & parityPos) != 0) {
                    xorSum ^= h[i];
                }
            }
            if (xorSum != 0) {
                syndrome |= parityPos;
            }
        }

        boolean hasError = (syndrome != 0);

        // Sendromu ikili (binary) formata çevirip K uzunluğuna sabitleme
        String syndromeBin = Integer.toBinaryString(syndrome);
        while (syndromeBin.length() < k) {
            syndromeBin = "0" + syndromeBin;
        }
        lblSyndrome.setText("Sendrom Kelimesi: " + syndromeBin + " (Konum: " + syndrome + ")");

        // Hata varsa düzelt (Corrector)
        if (hasError) {
            lblErrorSignal.setText("Error Signal: ⚠ HATA TESPİT EDİLDİ (Bit " + syndrome + ")");
            lblErrorSignal.setForeground(new Color(211, 47, 47));

            if (syndrome <= totalBits) {
                h[syndrome] = (h[syndrome] == 0) ? 1 : 0;
                // Arka plandaki bellek listesini de düzeltilmiş haliyle senkronize et
                memoryBits.set(syndrome - 1, h[syndrome]);
            }
            JOptionPane.showMessageDialog(this, "Sendrom kelimesinden yola çıkılarak " + syndrome + ". pozisyondaki yapay hata başarıyla teyit edildi ve düzeltildi.", "Hata Düzeltildi", JOptionPane.INFORMATION_MESSAGE);
        } else {
            lblErrorSignal.setText("Error Signal: ✓ VERİ TEMİZ (Hata Yok)");
            lblErrorSignal.setForeground(new Color(56, 142, 60));
        }

        // Temiz veriyi (Data Out) filtrele
        StringBuilder cleanDataStr = new StringBuilder();
        for (int i = 1; i <= totalBits; i++) {
            if (!isPowerOfTwo(i)) {
                cleanDataStr.append(h[i]);
            }
        }
        lblDataOut.setText("Data Out (Çıktı): " + cleanDataStr.toString());

        if (hasError) {
            refreshMemoryUI();
        }
    }

    private void clearResults() {
        lblSyndrome.setText("Sendrom Kelimesi: --");
        lblErrorSignal.setText("Error Signal: --");
        lblErrorSignal.setForeground(Color.GRAY);
        lblDataOut.setText("Data Out (Çıktı): --");
    }

    public static void main(String[] args) {
        // Swing arayüzünü güvenli iş parçacığında çalıştır
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new HammingSimulator().setVisible(true);
            }
        });
    }
}