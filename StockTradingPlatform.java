import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class StockTradingPlatform extends JFrame {

    static class Stock implements Serializable {
        String symbol;
        String name;
        double price;

        Stock(String symbol, String name, double price) {
            this.symbol = symbol;
            this.name = name;
            this.price = price;
        }
    }

    static class Holding implements Serializable {
        String symbol;
        int quantity;
        double avgBuyPrice;

        Holding(String symbol, int quantity, double avgBuyPrice) {
            this.symbol = symbol;
            this.quantity = quantity;
            this.avgBuyPrice = avgBuyPrice;
        }
    }

    static class Transaction implements Serializable {
        String type;
        String symbol;
        int quantity;
        double price;
        String timestamp;

        Transaction(String type, String symbol, int quantity, double price, String timestamp) {
            this.type = type;
            this.symbol = symbol;
            this.quantity = quantity;
            this.price = price;
            this.timestamp = timestamp;
        }

        public String toString() {
            return String.format("[%s] %s %d x %s @ %.2f", timestamp, type, quantity, symbol, price);
        }
    }

    static class Portfolio implements Serializable {
        double cashBalance;
        Map<String, Holding> holdings = new LinkedHashMap<>();
        List<Transaction> history = new ArrayList<>();

        Portfolio(double startingCash) {
            this.cashBalance = startingCash;
        }
    }

    private final Map<String, Stock> market = new LinkedHashMap<>();
    private Portfolio portfolio = new Portfolio(10000.0); // starting cash: $10,000
    private static final String SAVE_FILE = "portfolio.dat";
    private final Random random = new Random();

    private final DefaultTableModel marketModel =
            new DefaultTableModel(new Object[]{"Symbol", "Company", "Price"}, 0);
    private final DefaultTableModel portfolioModel =
            new DefaultTableModel(new Object[]{"Symbol", "Qty", "Avg Buy Price", "Current Price", "Market Value"}, 0);
    private final JTable marketTable = new JTable(marketModel);
    private final JTable portfolioTable = new JTable(portfolioModel);

    private final JLabel cashLabel = new JLabel();
    private final JLabel netWorthLabel = new JLabel();
    private final JTextField quantityField = new JTextField(5);
    private final DefaultListModel<String> historyListModel = new DefaultListModel<>();

    public StockTradingPlatform() {
        setTitle("Stock Trading Platform - CodeAlpha");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 650);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        seedMarket();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildMarketPanel(), buildPortfolioPanel());
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);
        add(buildTopPanel(), BorderLayout.NORTH);
        add(buildHistoryPanel(), BorderLayout.SOUTH);

        refreshAll();
    }

    private void seedMarket() {
        market.put("TECH", new Stock("TECH", "Techtron Inc.", 150.00));
        market.put("BANK", new Stock("BANK", "United Bank Corp", 85.50));
        market.put("FOOD", new Stock("FOOD", "Global Foods Ltd", 42.25));
        market.put("AUTO", new Stock("AUTO", "Speedy Motors", 210.75));
        market.put("ENRG", new Stock("ENRG", "Bright Energy Co", 63.10));
        market.put("PHRM", new Stock("PHRM", "MediCure Pharma", 98.40));
    }

    private JPanel buildTopPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        panel.setBorder(BorderFactory.createTitledBorder("Account"));

        cashLabel.setFont(cashLabel.getFont().deriveFont(Font.BOLD));
        netWorthLabel.setFont(netWorthLabel.getFont().deriveFont(Font.BOLD));
        panel.add(cashLabel);
        panel.add(netWorthLabel);

        JButton saveButton = new JButton("Save Portfolio");
        saveButton.addActionListener(this::onSave);
        panel.add(saveButton);

        JButton loadButton = new JButton("Load Portfolio");
        loadButton.addActionListener(this::onLoad);
        panel.add(loadButton);

        return panel;
    }

    private JPanel buildMarketPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Market Data"));
        panel.add(new JScrollPane(marketTable), BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refreshButton = new JButton("Refresh Prices");
        refreshButton.addActionListener(e -> {
            fluctuatePrices();
            refreshAll();
        });
        controls.add(refreshButton);

        controls.add(new JLabel("Qty:"));
        controls.add(quantityField);

        JButton buyButton = new JButton("Buy");
        buyButton.addActionListener(this::onBuy);
        controls.add(buyButton);

        JButton sellButton = new JButton("Sell");
        sellButton.addActionListener(this::onSell);
        controls.add(sellButton);

        panel.add(controls, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildPortfolioPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Your Portfolio"));
        panel.add(new JScrollPane(portfolioTable), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Transaction History"));
        JList<String> historyList = new JList<>(historyListModel);
        JScrollPane scroll = new JScrollPane(historyList);
        scroll.setPreferredSize(new Dimension(900, 140));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void fluctuatePrices() {
        for (Stock s : market.values()) {
            double changePercent = (random.nextDouble() * 6) - 3;
            s.price = Math.max(1.0, s.price * (1 + changePercent / 100.0));
        }
    }

    private Stock getSelectedStock() {
        int row = marketTable.getSelectedRow();
        if (row == -1) return null;
        String symbol = (String) marketModel.getValueAt(row, 0);
        return market.get(symbol);
    }

    private int readQuantity() {
        try {
            int qty = Integer.parseInt(quantityField.getText().trim());
            return qty > 0 ? qty : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void onBuy(ActionEvent e) {
        Stock stock = getSelectedStock();
        if (stock == null) {
            JOptionPane.showMessageDialog(this, "Select a stock from the market table first.");
            return;
        }
        int qty = readQuantity();
        if (qty <= 0) {
            JOptionPane.showMessageDialog(this, "Enter a valid positive quantity.");
            return;
        }

        double cost = stock.price * qty;
        if (cost > portfolio.cashBalance) {
            JOptionPane.showMessageDialog(this, "Insufficient cash balance for this purchase.");
            return;
        }

        Holding existing = portfolio.holdings.get(stock.symbol);
        if (existing == null) {
            portfolio.holdings.put(stock.symbol, new Holding(stock.symbol, qty, stock.price));
        } else {
            double totalCost = existing.avgBuyPrice * existing.quantity + cost;
            existing.quantity += qty;
            existing.avgBuyPrice = totalCost / existing.quantity;
        }

        portfolio.cashBalance -= cost;
        logTransaction("BUY", stock.symbol, qty, stock.price);
        refreshAll();
    }

    private void onSell(ActionEvent e) {
        Stock stock = getSelectedStock();
        if (stock == null) {
            JOptionPane.showMessageDialog(this, "Select a stock from the market table first.");
            return;
        }
        int qty = readQuantity();
        if (qty <= 0) {
            JOptionPane.showMessageDialog(this, "Enter a valid positive quantity.");
            return;
        }

        Holding existing = portfolio.holdings.get(stock.symbol);
        if (existing == null || existing.quantity < qty) {
            JOptionPane.showMessageDialog(this, "You don't own enough shares of " + stock.symbol + " to sell.");
            return;
        }

        existing.quantity -= qty;
        portfolio.cashBalance += stock.price * qty;
        if (existing.quantity == 0) {
            portfolio.holdings.remove(stock.symbol);
        }

        logTransaction("SELL", stock.symbol, qty, stock.price);
        refreshAll();
    }

    private void logTransaction(String type, String symbol, int qty, double price) {
        String timestamp = new SimpleDateFormat("MMM d, HH:mm:ss").format(new Date());
        Transaction t = new Transaction(type, symbol, qty, price, timestamp);
        portfolio.history.add(t);
        historyListModel.addElement(t.toString());
    }

    private void refreshAll() {
        marketModel.setRowCount(0);
        for (Stock s : market.values()) {
            marketModel.addRow(new Object[]{s.symbol, s.name, String.format("%.2f", s.price)});
        }

        portfolioModel.setRowCount(0);
        double holdingsValue = 0;
        for (Holding h : portfolio.holdings.values()) {
            Stock s = market.get(h.symbol);
            double currentPrice = s != null ? s.price : h.avgBuyPrice;
            double marketValue = currentPrice * h.quantity;
            holdingsValue += marketValue;
            portfolioModel.addRow(new Object[]{
                    h.symbol, h.quantity,
                    String.format("%.2f", h.avgBuyPrice),
                    String.format("%.2f", currentPrice),
                    String.format("%.2f", marketValue)
            });
        }

        cashLabel.setText(String.format("Cash: $%.2f", portfolio.cashBalance));
        netWorthLabel.setText(String.format("Net Worth: $%.2f", portfolio.cashBalance + holdingsValue));
    }

    private void onSave(ActionEvent e) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(SAVE_FILE))) {
            out.writeObject(portfolio);
            JOptionPane.showMessageDialog(this, "Portfolio saved to " + SAVE_FILE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to save: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onLoad(ActionEvent e) {
        File file = new File(SAVE_FILE);
        if (!file.exists()) {
            JOptionPane.showMessageDialog(this, "No saved portfolio found.");
            return;
        }
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            portfolio = (Portfolio) in.readObject();
            historyListModel.clear();
            for (Transaction t : portfolio.history) {
                historyListModel.addElement(t.toString());
            }
            refreshAll();
            JOptionPane.showMessageDialog(this, "Portfolio loaded.");
        } catch (IOException | ClassNotFoundException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StockTradingPlatform().setVisible(true));
    }
}
