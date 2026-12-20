<?php

namespace App\Database\Migrations;

use CodeIgniter\Database\Migration;

/** Pembayaran (cicilan / pelunasan) atas sebuah piutang. */
class CreateReceivablePayments extends Migration
{
    public function up()
    {
        $this->forge->addField([
            'id'            => ['type' => 'INT', 'constraint' => 11, 'unsigned' => true, 'auto_increment' => true],
            'receivable_id' => ['type' => 'INT', 'constraint' => 11, 'unsigned' => true],
            'user_id'       => ['type' => 'INT', 'constraint' => 11, 'unsigned' => true],
            'amount'        => ['type' => 'DECIMAL', 'constraint' => '15,2', 'default' => 0],
            'paid_date'     => ['type' => 'DATE'],
            'note'          => ['type' => 'TEXT', 'null' => true],
            'created_at'    => ['type' => 'DATETIME', 'null' => true],
            'updated_at'    => ['type' => 'DATETIME', 'null' => true],
        ]);
        $this->forge->addKey('id', true);
        $this->forge->addKey('receivable_id');
        $this->forge->addForeignKey('receivable_id', 'receivables', 'id', 'CASCADE', 'CASCADE');
        $this->forge->addForeignKey('user_id', 'users', 'id', 'CASCADE', 'CASCADE');
        $this->forge->createTable('receivable_payments');
    }

    public function down()
    {
        $this->forge->dropTable('receivable_payments', true);
    }
}
